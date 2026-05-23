package com.logistics.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.logistics.common.enums.ItemCategory;
import com.logistics.common.enums.OrderStatus;
import com.logistics.entity.*;
import com.logistics.mapper.*;
import com.logistics.service.DispatchService;
import com.logistics.service.NotificationService;
import com.logistics.util.AmapUtil;
import com.logistics.util.ZhipuAiUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DispatchServiceImpl implements DispatchService {

    private final OrderMapper orderMapper;
    private final DriverInfoMapper driverInfoMapper;
    private final UserMapper userMapper;
    private final DispatchRuleMapper dispatchRuleMapper;
    private final DispatchLogMapper dispatchLogMapper;
    private final AnomalyMapper anomalyMapper;
    private final OrderTrackMapper orderTrackMapper;
    private final NotificationService notificationService;
    private final ZhipuAiUtil zhipuAiUtil;
    private final VehicleDriverMapper vehicleDriverMapper;
    private final VehicleMapper vehicleMapper;

    @Override
    @Transactional
    public boolean dispatchOrder(Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null || order.getStatus() != OrderStatus.PENDING_ACCEPT.getCode()) return false;

        DispatchRule rule = dispatchRuleMapper.selectOne(
                new LambdaQueryWrapper<DispatchRule>().eq(DispatchRule::getIsActive, 1).last("LIMIT 1"));
        if (rule == null) {
            log.warn("没有激活的派单规则，orderId={}", orderId);
            return false;
        }

        BigDecimal senderLat = order.getSenderLat();
        BigDecimal senderLng = order.getSenderLng();
        if (senderLat == null || senderLng == null) {
            log.warn("订单无寄件坐标，跳过自动派单 orderId={}", orderId);
            return false;
        }

        List<DriverInfo> candidates = driverInfoMapper.findNearbyOnlineDrivers(
                senderLat, senderLng, rule.getMaxDistKm());

        if (candidates.isEmpty()) {
            recordDispatch(orderId, null, rule.getId(), rule.getStrategy(), 0, "附近无在线配送员", null);
            notificationService.sendAlertToAdmins("派单失败",
                    "订单 " + order.getOrderNo() + " 附近无在线配送员，需手动处理", orderId);
            return false;
        }

        // 按物品类型筛选具备对应车辆的配送员
        String requiredVehicleType = ItemCategory.getVehicleType(order.getItemType());
        List<DriverInfo> eligible = filterByVehicleType(candidates, requiredVehicleType);
        if (eligible.isEmpty()) {
            log.warn("订单 {} 需要 [{}] 但附近无匹配配送员，降级使用全部在线配送员", orderId, requiredVehicleType);
            eligible = candidates;
        }

        Long selectedDriverId;
        String aiAdvice = null;

        if (rule.getStrategy() == 0) {
            // 距离优先
            DriverInfo nearest = eligible.stream().min(Comparator.comparingDouble(d ->
                    AmapUtil.calcDistance(
                            senderLat.doubleValue(), senderLng.doubleValue(),
                            d.getCurrentLat().doubleValue(), d.getCurrentLng().doubleValue())))
                    .orElse(eligible.get(0));
            selectedDriverId = nearest.getUserId();
        } else if (rule.getStrategy() == 1) {
            // 负载均衡：选在单量最少的
            selectedDriverId = eligible.stream()
                    .min(Comparator.comparingInt(d ->
                            orderMapper.selectCount(new LambdaQueryWrapper<Order>()
                                    .eq(Order::getDriverId, d.getUserId())
                                    .in(Order::getStatus, 2, 3, 4)).intValue()))
                    .map(DriverInfo::getUserId)
                    .orElse(eligible.get(0).getUserId());
        } else {
            // 混合策略：调用 AI（含物品类型和车辆类型约束信息）
            String orderInfo = String.format("从[%s]到[%s]，距离约%.1fkm，重量%.1fkg，物品类型：%s，需要车辆类型：%s",
                    order.getSenderAddress(), order.getReceiverAddress(),
                    order.getDistanceKm() != null ? order.getDistanceKm().doubleValue() : 0,
                    order.getWeight() != null ? order.getWeight().doubleValue() : 0,
                    order.getItemType() != null ? order.getItemType() : "未知",
                    requiredVehicleType);
            String candidatesInfo = eligible.stream().map(d -> {
                User u = userMapper.selectById(d.getUserId());
                double dist = AmapUtil.calcDistance(
                        senderLat.doubleValue(), senderLng.doubleValue(),
                        d.getCurrentLat().doubleValue(), d.getCurrentLng().doubleValue());
                String vehicleDesc = getDriverVehicleDesc(d.getUserId());
                return String.format("配送员%s(ID:%d)：距离取件点%.1fkm，评分%.1f，今日完单%d件，车辆：%s",
                        u != null ? u.getRealName() : "未知", d.getUserId(),
                        dist, d.getRating().doubleValue(), d.getTodayOrders(), vehicleDesc);
            }).collect(Collectors.joining("\n"));

            aiAdvice = zhipuAiUtil.getDispatchAdvice(orderInfo, candidatesInfo);
            log.info("AI派单建议: {}", aiAdvice);
            selectedDriverId = parseDriverIdFromAiAdvice(aiAdvice, eligible.get(0).getUserId());
        }

        order.setDriverId(selectedDriverId);
        // 保持 PENDING_ACCEPT 状态，等待配送员主动接单
        orderMapper.updateById(order);

        recordDispatch(orderId, selectedDriverId, rule.getId(), rule.getStrategy(), 1, null, aiAdvice);

        // 记录派单事件到物流轨迹
        OrderTrack event = new OrderTrack();
        event.setOrderId(orderId);
        event.setDriverId(selectedDriverId);
        event.setRemark("系统已派单，等待配送员接单");
        event.setTrackTime(LocalDateTime.now());
        orderTrackMapper.insert(event);

        notificationService.sendOrderNotification(order.getUserId(), orderId, "已派单",
                "您的订单已派单，配送员确认后将开始取件", order.getOrderNo());

        // 推送给配送员的通知附带距离和收益信息，供接单弹窗展示
        DriverInfo selectedDriver = driverInfoMapper.selectOne(
                new LambdaQueryWrapper<DriverInfo>().eq(DriverInfo::getUserId, selectedDriverId));
        String distanceDesc = "";
        if (selectedDriver != null && selectedDriver.getCurrentLat() != null) {
            double dist = AmapUtil.calcDistance(
                    senderLat.doubleValue(), senderLng.doubleValue(),
                    selectedDriver.getCurrentLat().doubleValue(),
                    selectedDriver.getCurrentLng().doubleValue());
            distanceDesc = String.format("，取件点距您约%.1fkm", dist);
        }
        BigDecimal earnings = order.getPrice() != null
                ? order.getPrice().multiply(new BigDecimal("0.8")) : BigDecimal.ZERO;
        String driverContent = String.format(
                "新配送任务%s，预计收益¥%.2f，取件：%s，送至：%s",
                distanceDesc, earnings.doubleValue(),
                order.getSenderAddress(), order.getReceiverAddress());
        notificationService.sendOrderNotification(selectedDriverId, orderId, "新派单",
                driverContent, order.getOrderNo());

        log.info("订单 {} 派单成功，配送员 {}", orderId, selectedDriverId);
        return true;
    }

    @Override
    @Scheduled(fixedDelay = 60000)
    public void autoDispatchPendingOrders() {
        List<Order> pendingOrders = orderMapper.selectList(new LambdaQueryWrapper<Order>()
                .eq(Order::getStatus, OrderStatus.PENDING_ACCEPT.getCode())
                .isNull(Order::getDriverId)
                .lt(Order::getCreateTime, LocalDateTime.now().minusMinutes(2)));

        for (Order order : pendingOrders) {
            try {
                boolean success = dispatchOrder(order.getId());
                if (!success) {
                    log.warn("自动派单失败 orderId={}", order.getId());
                }
            } catch (Exception e) {
                log.error("自动派单异常 orderId={}: {}", order.getId(), e.getMessage());
            }
        }
    }

    @Override
    @Scheduled(fixedDelay = 300000)
    public void checkAnomalyOrders() {
        // 检查超时订单（配送中超过30分钟未签收超过预计时间）
        List<Order> timeoutOrders = orderMapper.selectList(new LambdaQueryWrapper<Order>()
                .eq(Order::getStatus, OrderStatus.DELIVERING.getCode())
                .lt(Order::getDeliverTime, LocalDateTime.now().minusMinutes(30)));

        for (Order order : timeoutOrders) {
            long anomalyCount = anomalyMapper.selectCount(new LambdaQueryWrapper<Anomaly>()
                    .eq(Anomaly::getOrderId, order.getId())
                    .eq(Anomaly::getAnomalyType, "配送超时"));
            if (anomalyCount > 0) continue;

            Anomaly anomaly = new Anomaly();
            anomaly.setOrderId(order.getId());
            anomaly.setDriverId(order.getDriverId() != null ? order.getDriverId() : 0L);
            anomaly.setAnomalyType("配送超时");
            anomaly.setDescription("系统预警：订单配送超时30分钟");
            anomaly.setStatus(0);

            String aiAnalysis = zhipuAiUtil.analyzeAnomaly(
                    "配送超时，预计送达时间：" + order.getDeliverTime() + "，当前时间：" + LocalDateTime.now());
            anomaly.setAiAnalysis(aiAnalysis);
            anomalyMapper.insert(anomaly);

            notificationService.sendAlertToAdmins(
                    "配送异常预警",
                    "订单" + order.getOrderNo() + "配送超时，请及时处理",
                    order.getId());
            log.warn("订单 {} 配送超时，已创建异常记录", order.getOrderNo());
        }

        // 检查轨迹长时间无更新（15分钟无轨迹）
        List<Order> deliveringOrders = orderMapper.selectList(new LambdaQueryWrapper<Order>()
                .eq(Order::getStatus, OrderStatus.DELIVERING.getCode()));
        for (Order order : deliveringOrders) {
            OrderTrack latestTrack = orderTrackMapper.selectOne(
                    new LambdaQueryWrapper<OrderTrack>()
                            .eq(OrderTrack::getOrderId, order.getId())
                            .orderByDesc(OrderTrack::getTrackTime)
                            .last("LIMIT 1"));
            if (latestTrack != null &&
                    latestTrack.getTrackTime().isBefore(LocalDateTime.now().minusMinutes(15))) {
                notificationService.sendAlertToAdmins(
                        "轨迹异常预警",
                        "订单" + order.getOrderNo() + "已超15分钟无轨迹更新",
                        order.getId());
            }
        }
    }

    private void recordDispatch(Long orderId, Long driverId, Long ruleId, Integer strategy,
                                  Integer result, String failReason, String aiAdvice) {
        DispatchLog log = new DispatchLog();
        log.setOrderId(orderId);
        log.setDriverId(driverId);
        log.setRuleId(ruleId);
        log.setStrategy(strategy);
        log.setResult(result);
        log.setFailReason(failReason);
        log.setAiAdvice(aiAdvice);
        dispatchLogMapper.insert(log);
    }

    private Long parseDriverIdFromAiAdvice(String aiAdvice, Long defaultId) {
        try {
            com.alibaba.fastjson2.JSONObject obj = com.alibaba.fastjson2.JSON.parseObject(aiAdvice);
            return obj.getLong("driver_id");
        } catch (Exception e) {
            return defaultId;
        }
    }

    /**
     * 从候选配送员中过滤出具备指定车辆类型的配送员
     * 若该配送员未绑定车辆，则仅在需要普通快递车时视为符合
     */
    private List<DriverInfo> filterByVehicleType(List<DriverInfo> candidates, String requiredVehicleType) {
        return candidates.stream().filter(driver -> {
            VehicleDriver binding = vehicleDriverMapper.selectOne(
                    new LambdaQueryWrapper<VehicleDriver>()
                            .eq(VehicleDriver::getDriverId, driver.getUserId())
                            .eq(VehicleDriver::getStatus, 1));
            if (binding == null) {
                return "普通快递车".equals(requiredVehicleType);
            }
            Vehicle vehicle = vehicleMapper.selectById(binding.getVehicleId());
            return vehicle != null && requiredVehicleType.equals(vehicle.getType());
        }).collect(Collectors.toList());
    }

    /**
     * 获取配送员绑定车辆的描述，用于 AI 派单提示词
     */
    private String getDriverVehicleDesc(Long driverId) {
        VehicleDriver binding = vehicleDriverMapper.selectOne(
                new LambdaQueryWrapper<VehicleDriver>()
                        .eq(VehicleDriver::getDriverId, driverId)
                        .eq(VehicleDriver::getStatus, 1));
        if (binding == null) return "无绑定车辆";
        Vehicle vehicle = vehicleMapper.selectById(binding.getVehicleId());
        return vehicle != null ? vehicle.getType() + "(" + vehicle.getPlateNo() + ")" : "无绑定车辆";
    }
}
