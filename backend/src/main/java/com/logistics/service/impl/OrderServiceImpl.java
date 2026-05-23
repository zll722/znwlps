package com.logistics.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.logistics.common.PageResult;
import com.logistics.common.enums.OrderStatus;
import com.logistics.dto.OrderCreateDTO;
import com.logistics.dto.PageQueryDTO;
import com.logistics.entity.*;
import com.logistics.exception.BusinessException;
import com.logistics.mapper.*;
import com.logistics.common.enums.ItemCategory;
import com.logistics.service.NotificationService;
import com.logistics.service.OrderService;
import com.logistics.service.WarehouseService;
import com.logistics.util.AmapUtil;
import com.logistics.vo.NearbyOrderVO;
import com.logistics.vo.OrderVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderMapper orderMapper;
    private final OrderTrackMapper orderTrackMapper;
    private final UserMapper userMapper;
    private final DriverInfoMapper driverInfoMapper;
    private final ReviewMapper reviewMapper;
    private final NotificationService notificationService;
    private final AmapUtil amapUtil;
    private final WarehouseService warehouseService;
    private final WarehouseMapper warehouseMapper;
    private final VehicleDriverMapper vehicleDriverMapper;
    private final VehicleMapper vehicleMapper;

    @Override
    public Map<String, Object> estimate(OrderCreateDTO dto) {
        double distanceKm = 5.0;
        if (dto.getSenderLat() != null && dto.getSenderLng() != null
                && dto.getReceiverLat() != null && dto.getReceiverLng() != null) {
            distanceKm = AmapUtil.calcDistance(
                    dto.getSenderLat().doubleValue(), dto.getSenderLng().doubleValue(),
                    dto.getReceiverLat().doubleValue(), dto.getReceiverLng().doubleValue());
        }
        BigDecimal weight = dto.getWeight() != null ? dto.getWeight() : BigDecimal.ONE;
        BigDecimal price = calcPrice(distanceKm, weight.doubleValue());

        Map<String, Object> result = new HashMap<>();
        result.put("distanceKm", BigDecimal.valueOf(distanceKm).setScale(2, RoundingMode.HALF_UP));
        result.put("price", price);
        return result;
    }

    @Override
    @Transactional
    public OrderVO createOrder(Long userId, OrderCreateDTO dto) {
        Order order = new Order();
        order.setOrderNo(generateOrderNo());
        order.setUserId(userId);
        order.setSenderName(dto.getSenderName());
        order.setSenderPhone(dto.getSenderPhone());
        order.setSenderAddress(dto.getSenderAddress());
        order.setSenderLat(dto.getSenderLat());
        order.setSenderLng(dto.getSenderLng());
        order.setReceiverName(dto.getReceiverName());
        order.setReceiverPhone(dto.getReceiverPhone());
        order.setReceiverAddress(dto.getReceiverAddress());
        order.setReceiverLat(dto.getReceiverLat());
        order.setReceiverLng(dto.getReceiverLng());
        order.setItemType(dto.getItemType());
        order.setWeight(dto.getWeight());
        order.setVolume(dto.getVolume());
        order.setRemark(dto.getRemark());
        order.setStatus(OrderStatus.PENDING_PAY.getCode());
        order.setPayStatus(0);
        order.setQrCode(UUID.randomUUID().toString().replace("-", ""));

        Map<String, Object> estimate = estimate(dto);
        order.setDistanceKm((BigDecimal) estimate.get("distanceKm"));
        order.setPrice((BigDecimal) estimate.get("price"));
        order.setDeliverTime(LocalDateTime.now().plusHours(2));

        orderMapper.insert(order);
        return toVO(order);
    }

    @Override
    @Transactional
    public OrderVO payOrder(Long userId, Long orderId) {
        Order order = getAndCheckOrder(orderId, userId, null, OrderStatus.PENDING_PAY.getCode());
        order.setPayStatus(1);
        order.setPayTime(LocalDateTime.now());
        order.setStatus(OrderStatus.PENDING_ACCEPT.getCode());
        orderMapper.updateById(order);

        recordEvent(orderId, null, "订单已支付，等待派单");
        notificationService.sendOrderNotification(userId, orderId, "待接单",
                "您的订单已支付成功，等待配送员接单", order.getOrderNo());
        return toVO(order);
    }

    @Override
    @Transactional
    public OrderVO cancelOrder(Long userId, Long orderId, String reason) {
        Order order = getAndCheckOrder(orderId, userId, null, null);
        if (order.getStatus() >= OrderStatus.ACCEPTED.getCode()) {
            throw new BusinessException(400, "配送员已接单，无法取消");
        }
        order.setStatus(OrderStatus.CANCELLED.getCode());
        order.setCancelReason(reason);
        orderMapper.updateById(order);
        // 若已派单但配送员尚未接单，通知配送员订单已取消
        if (order.getDriverId() != null) {
            notificationService.sendOrderNotification(order.getDriverId(), orderId, "订单已取消",
                    "订单 " + order.getOrderNo() + " 已被用户取消", order.getOrderNo());
        }
        return toVO(order);
    }

    @Override
    @Transactional
    public OrderVO confirmReceive(Long userId, Long orderId) {
        Order order = getAndCheckOrder(orderId, userId, null, OrderStatus.DELIVERED.getCode());
        order.setStatus(OrderStatus.FINISHED.getCode());
        order.setFinishTime(LocalDateTime.now());
        orderMapper.updateById(order);

        recordEvent(orderId, order.getDriverId(), "已签收，感谢使用");
        if (order.getDriverId() != null) {
            DriverInfo info = driverInfoMapper.selectOne(
                    new LambdaQueryWrapper<DriverInfo>().eq(DriverInfo::getUserId, order.getDriverId()));
            if (info != null) {
                info.setTotalOrders(info.getTotalOrders() + 1);
                info.setTodayOrders(info.getTodayOrders() + 1);
                driverInfoMapper.updateById(info);
            }
            notificationService.sendOrderNotification(order.getDriverId(), orderId, "已签收",
                    "订单已签收，感谢您的服务！", order.getOrderNo());
        }
        return toVO(order);
    }

    @Override
    @Transactional
    public void submitReview(Long userId, Long orderId, Integer rating, String content) {
        Order order = orderMapper.selectById(orderId);
        if (order == null || !order.getUserId().equals(userId)) {
            throw new BusinessException("订单不存在");
        }
        if (order.getStatus() != OrderStatus.FINISHED.getCode()) {
            throw new BusinessException("只能对已完成订单评价");
        }
        long cnt = reviewMapper.selectCount(new LambdaQueryWrapper<Review>().eq(Review::getOrderId, orderId));
        if (cnt > 0) throw new BusinessException("已评价过该订单");

        Review review = new Review();
        review.setOrderId(orderId);
        review.setUserId(userId);
        review.setDriverId(order.getDriverId());
        review.setRating(rating);
        review.setContent(content);
        reviewMapper.insert(review);

        DriverInfo info = driverInfoMapper.selectOne(
                new LambdaQueryWrapper<DriverInfo>().eq(DriverInfo::getUserId, order.getDriverId()));
        if (info != null) {
            double avgRating = reviewMapper.selectDriverRatings(1000).stream()
                    .filter(m -> order.getDriverId().equals(((Number) m.get("driver_id")).longValue()))
                    .mapToDouble(m -> ((Number) m.get("avg_rating")).doubleValue())
                    .findFirst().orElse(rating);
            info.setRating(BigDecimal.valueOf(avgRating).setScale(2, RoundingMode.HALF_UP));
            driverInfoMapper.updateById(info);
        }
    }

    @Override
    public OrderVO getOrderDetail(Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) throw new BusinessException("订单不存在");
        return toVO(order);
    }

    @Override
    public PageResult<OrderVO> pageOrders(PageQueryDTO query, Long userId, Long driverId) {
        Page<OrderVO> page = new Page<>(query.getCurrent(), query.getSize());
        orderMapper.selectOrderPage(page, userId, driverId, query.getStatus(), query.getStatusList(), query.getKeyword());
        for (OrderVO vo : page.getRecords()) {
            for (OrderStatus s : OrderStatus.values()) {
                if (s.getCode() == vo.getStatus()) { vo.setStatusDesc(s.getDesc()); break; }
            }
        }
        return PageResult.of(page.getTotal(), page.getRecords(), page.getCurrent(), page.getSize());
    }

    /**
     * 查询配送员当前绑定的活跃车辆类型，无绑定时返回 null
     */
    private String getDriverVehicleType(Long driverId) {
        VehicleDriver vd = vehicleDriverMapper.selectOne(
                new LambdaQueryWrapper<VehicleDriver>()
                        .eq(VehicleDriver::getDriverId, driverId)
                        .eq(VehicleDriver::getStatus, 1)
                        .orderByDesc(VehicleDriver::getBindTime)
                        .last("LIMIT 1"));
        if (vd == null) return null;
        Vehicle vehicle = vehicleMapper.selectById(vd.getVehicleId());
        return vehicle != null ? vehicle.getType() : null;
    }

    @Override
    @Transactional
    public OrderVO driverAccept(Long driverId, Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) throw new BusinessException("订单不存在");
        if (order.getStatus() != OrderStatus.PENDING_ACCEPT.getCode()) {
            throw new BusinessException("订单状态不正确，无法接单");
        }
        // 已派单的订单只允许指定配送员接单
        if (order.getDriverId() != null && !order.getDriverId().equals(driverId)) {
            throw new BusinessException("该订单已指派给其他配送员，无法接单");
        }
        // 车辆类型校验：配送员车辆必须与订单物品类型匹配
        String requiredVehicleType = ItemCategory.getVehicleType(order.getItemType());
        String driverVehicleType = getDriverVehicleType(driverId);
        if (driverVehicleType == null) {
            throw new BusinessException("您当前没有绑定可用车辆，无法接单，请联系管理员分配车辆");
        }
        if (!driverVehicleType.equals(requiredVehicleType)) {
            throw new BusinessException("您的车辆（" + driverVehicleType + "）不符合本单要求（" + requiredVehicleType + "），无法接单");
        }
        order.setDriverId(driverId);
        order.setStatus(OrderStatus.ACCEPTED.getCode());
        orderMapper.updateById(order);

        recordEvent(orderId, driverId, "配送员已接单，正在前往取件");
        notificationService.sendOrderNotification(order.getUserId(), orderId, "已接单",
                "您的订单已被接单，配送员正在前往取件", order.getOrderNo());
        return toVO(order);
    }

    @Override
    @Transactional
    public OrderVO driverPickup(Long driverId, Long orderId) {
        Order order = getAndCheckOrder(orderId, null, driverId, OrderStatus.ACCEPTED.getCode());
        order.setStatus(OrderStatus.PICKING.getCode());
        order.setPickTime(LocalDateTime.now());
        orderMapper.updateById(order);

        String warehouseEvent = "配送员已取件，正在配送途中";
        if (order.getSenderLat() != null && order.getSenderLng() != null) {
            int warehouseType = ItemCategory.getWarehouseType(order.getItemType());
            Warehouse nearest = warehouseService.findNearestWarehouse(
                    order.getSenderLat(), order.getSenderLng(), warehouseType);
            if (nearest != null) {
                User driver = userMapper.selectById(driverId);
                String driverName = driver != null ? driver.getRealName() : "配送员";
                String itemName = StringUtils.hasText(order.getItemType()) ? order.getItemType() : "普通包裹";
                warehouseService.stockIn(orderId, nearest.getId(), itemName, driverName);
                warehouseEvent = "包裹已入库【" + nearest.getName() + "】，正在转运处理";
            }
        }
        recordEvent(orderId, driverId, warehouseEvent);
        notificationService.sendOrderNotification(order.getUserId(), orderId, "取件中",
                warehouseEvent, order.getOrderNo());
        return toVO(order);
    }

    @Override
    @Transactional
    public OrderVO driverStartDeliver(Long driverId, Long orderId) {
        Order order = getAndCheckOrder(orderId, null, driverId, OrderStatus.PICKING.getCode());
        order.setStatus(OrderStatus.DELIVERING.getCode());
        orderMapper.updateById(order);

        String deliverEvent = "包裹已开始派送";
        User deliverDriver = userMapper.selectById(driverId);
        String driverName = deliverDriver != null ? deliverDriver.getRealName() : "配送员";
        Stock inStock = warehouseService.findInStockByOrderId(orderId);
        if (inStock != null) {
            Warehouse wh = warehouseMapper.selectById(inStock.getWarehouseId());
            warehouseService.stockOut(orderId, driverName);
            if (wh != null) {
                deliverEvent = "包裹已从【" + wh.getName() + "】出库，正在派送途中";
            }
        }
        recordEvent(orderId, driverId, deliverEvent);
        notificationService.sendOrderNotification(order.getUserId(), orderId, "配送中",
                "您的包裹正在配送中，预计" + order.getDeliverTime() + "前送达", order.getOrderNo());
        return toVO(order);
    }

    @Override
    @Transactional
    public OrderVO driverFinish(Long driverId, Long orderId) {
        Order order = getAndCheckOrder(orderId, null, driverId, OrderStatus.DELIVERING.getCode());
        order.setStatus(OrderStatus.DELIVERED.getCode());
        orderMapper.updateById(order);

        recordEvent(orderId, driverId, "包裹已送达，请确认签收");
        notificationService.sendOrderNotification(order.getUserId(), orderId, "已送达",
                "您的包裹已送达，请确认签收并给予评价", order.getOrderNo());
        return toVO(order);
    }

    @Override
    public void uploadTrack(Long orderId, Long driverId, BigDecimal lat, BigDecimal lng, String remark) {
        OrderTrack track = new OrderTrack();
        track.setOrderId(orderId);
        track.setDriverId(driverId);
        track.setLat(lat);
        track.setLng(lng);
        track.setRemark(remark);
        track.setTrackTime(LocalDateTime.now());
        orderTrackMapper.insert(track);
    }

    @Override
    public List<OrderTrack> getTrackList(Long orderId) {
        return orderTrackMapper.selectList(new LambdaQueryWrapper<OrderTrack>()
                .eq(OrderTrack::getOrderId, orderId)
                .orderByAsc(OrderTrack::getTrackTime));
    }

    @Override
    @Transactional
    public OrderVO adminDispatch(Long orderId, Long driverId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) throw new BusinessException("订单不存在");

        DriverInfo driverInfo = driverInfoMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<DriverInfo>()
                        .eq(DriverInfo::getUserId, driverId));
        if (driverInfo == null || driverInfo.getOnlineStatus() != 1) {
            throw new BusinessException(400, "该配送员当前不在线，无法派单");
        }

        // 通知原配送员（如有，且为转派场景）
        Long oldDriverId = order.getDriverId();
        if (oldDriverId != null && !oldDriverId.equals(driverId)) {
            notificationService.sendOrderNotification(oldDriverId, orderId, "订单已转派",
                    "订单 " + order.getOrderNo() + " 已由管理员转派给其他配送员", order.getOrderNo());
        }

        order.setDriverId(driverId);
        // 待接单或异常状态均重置为待接单，等配送员确认
        if (order.getStatus() == OrderStatus.PENDING_ACCEPT.getCode()
                || order.getStatus() == OrderStatus.ANOMALY.getCode()) {
            order.setStatus(OrderStatus.PENDING_ACCEPT.getCode());
        }
        orderMapper.updateById(order);

        recordEvent(orderId, driverId, "管理员已派单，等待配送员接单");
        notificationService.sendOrderNotification(order.getUserId(), orderId, "已派单",
                "您的订单已指派配送员，请耐心等待", order.getOrderNo());
        notificationService.sendOrderNotification(driverId, orderId, "待接单",
                "管理员为您分配了新订单，请及时确认接单", order.getOrderNo());
        return toVO(order);
    }

    @Override
    @Transactional
    public OrderVO adminClose(Long orderId, String reason) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) throw new BusinessException("订单不存在");
        order.setStatus(OrderStatus.CANCELLED.getCode());
        order.setCancelReason(reason);
        orderMapper.updateById(order);
        return toVO(order);
    }

    private Order getAndCheckOrder(Long orderId, Long userId, Long driverId, Integer requiredStatus) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) throw new BusinessException("订单不存在");
        if (userId != null && !order.getUserId().equals(userId)) {
            throw new BusinessException("无权操作此订单");
        }
        if (driverId != null && !driverId.equals(order.getDriverId())) {
            throw new BusinessException("无权操作此订单");
        }
        if (requiredStatus != null && !order.getStatus().equals(requiredStatus)) {
            throw new BusinessException("订单当前状态不允许此操作");
        }
        return order;
    }

    private OrderVO toVO(Order order) {
        OrderVO vo = new OrderVO();
        vo.setId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setUserId(order.getUserId());
        vo.setDriverId(order.getDriverId());
        vo.setSenderName(order.getSenderName());
        vo.setSenderPhone(order.getSenderPhone());
        vo.setSenderAddress(order.getSenderAddress());
        vo.setSenderLat(order.getSenderLat());
        vo.setSenderLng(order.getSenderLng());
        vo.setReceiverName(order.getReceiverName());
        vo.setReceiverPhone(order.getReceiverPhone());
        vo.setReceiverAddress(order.getReceiverAddress());
        vo.setReceiverLat(order.getReceiverLat());
        vo.setReceiverLng(order.getReceiverLng());
        vo.setItemType(order.getItemType());
        vo.setWeight(order.getWeight());
        vo.setVolume(order.getVolume());
        vo.setRemark(order.getRemark());
        vo.setDistanceKm(order.getDistanceKm());
        vo.setPrice(order.getPrice());
        vo.setStatus(order.getStatus());
        String statusDesc = "";
        for (OrderStatus s : OrderStatus.values()) {
            if (s.getCode() == order.getStatus()) { statusDesc = s.getDesc(); break; }
        }
        vo.setStatusDesc(statusDesc);
        vo.setPayStatus(order.getPayStatus());
        vo.setPayTime(order.getPayTime());
        vo.setPickTime(order.getPickTime());
        vo.setDeliverTime(order.getDeliverTime());
        vo.setFinishTime(order.getFinishTime());
        vo.setCancelReason(order.getCancelReason());
        vo.setQrCode(order.getQrCode());
        vo.setCreateTime(order.getCreateTime());
        long reviewCnt = reviewMapper.selectCount(
                new LambdaQueryWrapper<Review>().eq(Review::getOrderId, order.getId()));
        vo.setHasReviewed(reviewCnt > 0);

        if (order.getUserId() != null) {
            User user = userMapper.selectById(order.getUserId());
            if (user != null) vo.setUserName(user.getRealName());
        }
        if (order.getDriverId() != null) {
            User driver = userMapper.selectById(order.getDriverId());
            if (driver != null) {
                vo.setDriverName(driver.getRealName());
                vo.setDriverPhone(driver.getPhone());
                vo.setDriverAvatar(driver.getAvatar());
            }
        }
        Stock inStockForVO = warehouseService.findInStockByOrderId(order.getId());
        if (inStockForVO != null) {
            Warehouse whForVO = warehouseMapper.selectById(inStockForVO.getWarehouseId());
            if (whForVO != null) vo.setWarehouseName(whForVO.getName());
        }
        return vo;
    }

    /**
     * 向 t_order_track 写入无 GPS 坐标的状态事件，供用户端物流时间线展示
     */
    private void recordEvent(Long orderId, Long driverId, String remark) {
        OrderTrack event = new OrderTrack();
        event.setOrderId(orderId);
        event.setDriverId(driverId);
        event.setRemark(remark);
        event.setTrackTime(LocalDateTime.now());
        orderTrackMapper.insert(event);
    }

    @Override
    @Transactional
    public OrderVO driverReject(Long driverId, Long orderId, String reason) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) throw new BusinessException("订单不存在");
        if (order.getStatus() != OrderStatus.PENDING_ACCEPT.getCode()) {
            throw new BusinessException("只能拒绝待接单状态的订单");
        }
        if (!driverId.equals(order.getDriverId())) {
            throw new BusinessException("无权操作此订单");
        }
        // 用 LambdaUpdateWrapper 显式将 driver_id 置为 NULL
        // 不能用 updateById，MyBatis-Plus 默认忽略 null 字段
        orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                .eq(Order::getId, orderId)
                .set(Order::getDriverId, null));
        order.setDriverId(null);

        String rejectReason = (reason != null && !reason.isBlank()) ? reason : "配送员拒单";
        recordEvent(orderId, driverId, "配送员拒单：" + rejectReason);
        notificationService.sendOrderNotification(order.getUserId(), orderId, "拒单",
                "配送员暂时无法接单，系统将重新为您安排配送员", order.getOrderNo());
        notificationService.sendAlertToAdmins("配送员拒单",
                "订单 " + order.getOrderNo() + " 被配送员拒单，原因：" + rejectReason + "，请重新派单", orderId);
        return toVO(order);
    }

    @Override
    public List<NearbyOrderVO> findNearbyOrders(Long driverId, BigDecimal driverLat, BigDecimal driverLng, BigDecimal maxDistKm) {
        String vehicleType = getDriverVehicleType(driverId);
        List<String> itemTypes = vehicleType != null
                ? ItemCategory.getItemTypesByVehicleType(vehicleType)
                : null;
        List<NearbyOrderVO> orders = orderMapper.findNearbyOrders(driverLat, driverLng, maxDistKm, itemTypes);
        for (NearbyOrderVO vo : orders) {
            if (vo.getPrice() != null) {
                vo.setEarnings(vo.getPrice().multiply(new BigDecimal("0.8"))
                        .setScale(2, RoundingMode.HALF_UP));
            }
            vo.setRequiredVehicleType(ItemCategory.getVehicleType(vo.getItemType()));
        }
        return orders;
    }

    private String generateOrderNo() {
        return "LD" + System.currentTimeMillis() + (int)(Math.random() * 1000);
    }

    private BigDecimal calcPrice(double distanceKm, double weightKg) {
        BigDecimal base = new BigDecimal("8.00");
        BigDecimal distFee = distanceKm > 5
                ? BigDecimal.valueOf((distanceKm - 5) * 1.5).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        BigDecimal weightFee = weightKg > 5
                ? BigDecimal.valueOf((weightKg - 5) * 2.0).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        return base.add(distFee).add(weightFee).setScale(2, RoundingMode.HALF_UP);
    }
}
