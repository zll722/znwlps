package com.logistics.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.logistics.common.PageResult;
import com.logistics.common.Result;
import com.logistics.dto.OrderCreateDTO;
import com.logistics.dto.PageQueryDTO;
import com.logistics.dto.ReviewDTO;
import com.logistics.dto.TrackPointDTO;
import com.logistics.common.enums.OrderStatus;
import com.logistics.entity.Anomaly;
import com.logistics.entity.DriverInfo;
import com.logistics.entity.Order;
import com.logistics.entity.OrderTrack;
import com.logistics.mapper.AnomalyMapper;
import com.logistics.mapper.DriverInfoMapper;
import com.logistics.mapper.OrderMapper;
import com.logistics.security.LoginUser;
import com.logistics.service.NotificationService;
import com.logistics.service.OrderService;
import com.logistics.util.FileUtil;
import com.logistics.vo.NearbyOrderVO;
import com.logistics.vo.OrderVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Tag(name = "订单接口")
@RestController
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final NotificationService notificationService;
    private final FileUtil fileUtil;
    private final AnomalyMapper anomalyMapper;
    private final OrderMapper orderMapper;
    private final DriverInfoMapper driverInfoMapper;

    // ===== 普通用户 =====

    @Operation(summary = "费用预估")
    @PostMapping("/api/order/estimate")
    public Result<Map<String, Object>> estimate(@RequestBody OrderCreateDTO dto) {
        return Result.ok(orderService.estimate(dto));
    }

    @Operation(summary = "创建订单")
    @PostMapping("/api/order/create")
    public Result<OrderVO> createOrder(@AuthenticationPrincipal LoginUser loginUser,
                                        @Valid @RequestBody OrderCreateDTO dto) {
        return Result.ok(orderService.createOrder(loginUser.getUserId(), dto));
    }

    @Operation(summary = "模拟支付")
    @PostMapping("/api/order/{id}/pay")
    public Result<OrderVO> payOrder(@AuthenticationPrincipal LoginUser loginUser,
                                     @PathVariable Long id) {
        return Result.ok(orderService.payOrder(loginUser.getUserId(), id));
    }

    @Operation(summary = "取消订单")
    @PutMapping("/api/order/{id}/cancel")
    public Result<OrderVO> cancelOrder(@AuthenticationPrincipal LoginUser loginUser,
                                        @PathVariable Long id,
                                        @RequestBody(required = false) Map<String, String> body) {
        String reason = body != null ? body.get("reason") : "用户主动取消";
        return Result.ok(orderService.cancelOrder(loginUser.getUserId(), id, reason));
    }

    @Operation(summary = "确认签收")
    @PutMapping("/api/order/{id}/confirm")
    public Result<OrderVO> confirmReceive(@AuthenticationPrincipal LoginUser loginUser,
                                           @PathVariable Long id) {
        return Result.ok(orderService.confirmReceive(loginUser.getUserId(), id));
    }

    @Operation(summary = "提交评价")
    @PostMapping("/api/order/{id}/review")
    public Result<Void> submitReview(@AuthenticationPrincipal LoginUser loginUser,
                                      @PathVariable Long id,
                                      @Valid @RequestBody ReviewDTO dto) {
        orderService.submitReview(loginUser.getUserId(), id, dto.getRating(), dto.getContent());
        return Result.ok();
    }

    @Operation(summary = "我的订单列表")
    @GetMapping("/api/user/orders")
    public Result<PageResult<OrderVO>> myOrders(@AuthenticationPrincipal LoginUser loginUser,
                                                 PageQueryDTO query) {
        return Result.ok(orderService.pageOrders(query, loginUser.getUserId(), null));
    }

    @Operation(summary = "订单详情")
    @GetMapping("/api/order/{id}")
    public Result<OrderVO> orderDetail(@PathVariable Long id) {
        return Result.ok(orderService.getOrderDetail(id));
    }

    @Operation(summary = "查询物流轨迹")
    @GetMapping("/api/order/{id}/track")
    public Result<List<OrderTrack>> getTrack(@PathVariable Long id) {
        return Result.ok(orderService.getTrackList(id));
    }

    @Operation(summary = "消息通知列表")
    @GetMapping("/api/order/notifications")
    public Result<?> getNotifications(@AuthenticationPrincipal LoginUser loginUser) {
        return Result.ok(notificationService.listByUser(loginUser.getUserId()));
    }

    @Operation(summary = "标记通知已读")
    @PutMapping("/api/order/notifications/{id}/read")
    public Result<Void> markRead(@AuthenticationPrincipal LoginUser loginUser, @PathVariable Long id) {
        notificationService.markRead(loginUser.getUserId(), id);
        return Result.ok();
    }

    // ===== 配送员 =====

    @Operation(summary = "配送员-附近可接订单")
    @GetMapping("/api/driver/nearby-orders")
    public Result<java.util.List<NearbyOrderVO>> nearbyOrders(
            @AuthenticationPrincipal LoginUser loginUser,
            @RequestParam(defaultValue = "10") java.math.BigDecimal maxDistKm) {
        DriverInfo driverInfo = driverInfoMapper.selectOne(
                new LambdaQueryWrapper<DriverInfo>().eq(DriverInfo::getUserId, loginUser.getUserId()));
        if (driverInfo == null || driverInfo.getCurrentLat() == null || driverInfo.getCurrentLng() == null) {
            return Result.ok(java.util.Collections.emptyList());
        }
        return Result.ok(orderService.findNearbyOrders(
                loginUser.getUserId(),
                driverInfo.getCurrentLat(), driverInfo.getCurrentLng(), maxDistKm));
    }

    @Operation(summary = "配送员订单列表")
    @GetMapping("/api/driver/orders")
    public Result<PageResult<OrderVO>> driverOrders(@AuthenticationPrincipal LoginUser loginUser,
                                                      PageQueryDTO query) {
        return Result.ok(orderService.pageOrders(query, null, loginUser.getUserId()));
    }

    @Operation(summary = "拒单（派单后、接单前）")
    @PutMapping("/api/driver/orders/{id}/reject")
    public Result<OrderVO> rejectOrder(@AuthenticationPrincipal LoginUser loginUser,
                                        @PathVariable Long id,
                                        @RequestBody(required = false) Map<String, String> body) {
        String reason = body != null ? body.get("reason") : null;
        return Result.ok(orderService.driverReject(loginUser.getUserId(), id, reason));
    }

    @Operation(summary = "主动接单")
    @PutMapping("/api/driver/orders/{id}/accept")
    public Result<OrderVO> acceptOrder(@AuthenticationPrincipal LoginUser loginUser,
                                        @PathVariable Long id) {
        return Result.ok(orderService.driverAccept(loginUser.getUserId(), id));
    }

    @Operation(summary = "扫码取件")
    @PutMapping("/api/driver/orders/{id}/pickup")
    public Result<OrderVO> pickupOrder(@AuthenticationPrincipal LoginUser loginUser,
                                        @PathVariable Long id) {
        return Result.ok(orderService.driverPickup(loginUser.getUserId(), id));
    }

    @Operation(summary = "开始配送")
    @PutMapping("/api/driver/orders/{id}/delivering")
    public Result<OrderVO> startDeliver(@AuthenticationPrincipal LoginUser loginUser,
                                         @PathVariable Long id) {
        return Result.ok(orderService.driverStartDeliver(loginUser.getUserId(), id));
    }

    @Operation(summary = "确认签收")
    @PutMapping("/api/driver/orders/{id}/finish")
    public Result<OrderVO> finishOrder(@AuthenticationPrincipal LoginUser loginUser,
                                        @PathVariable Long id) {
        return Result.ok(orderService.driverFinish(loginUser.getUserId(), id));
    }

    @Operation(summary = "上报轨迹点")
    @PostMapping("/api/order/{id}/track")
    public Result<Void> uploadTrack(@AuthenticationPrincipal LoginUser loginUser,
                                     @PathVariable Long id,
                                     @Valid @RequestBody TrackPointDTO dto) {
        orderService.uploadTrack(id, loginUser.getUserId(), dto.getLat(), dto.getLng(), dto.getRemark());
        return Result.ok();
    }

    @Operation(summary = "配送员-上报异常")
    @PostMapping("/api/driver/anomaly")
    public Result<Void> reportAnomaly(@AuthenticationPrincipal LoginUser loginUser,
                                       @RequestParam Long orderId,
                                       @RequestParam String anomalyType,
                                       @RequestParam(required = false) String description,
                                       @RequestParam(required = false) MultipartFile[] images) {
        Anomaly anomaly = new Anomaly();
        anomaly.setOrderId(orderId);
        anomaly.setDriverId(loginUser.getUserId());
        anomaly.setAnomalyType(anomalyType);
        anomaly.setDescription(description);
        anomaly.setStatus(0);

        if (images != null && images.length > 0) {
            String imgPaths = Arrays.stream(images)
                    .map(f -> fileUtil.upload(f, "anomaly"))
                    .collect(Collectors.joining(","));
            anomaly.setImages(imgPaths);
        }
        anomalyMapper.insert(anomaly);

        // 将订单状态更新为异常，并写入轨迹事件
        Order order = orderMapper.selectById(orderId);
        if (order != null) {
            order.setStatus(OrderStatus.ANOMALY.getCode());
            orderMapper.updateById(order);

            orderService.uploadTrack(orderId, loginUser.getUserId(), null, null, "配送异常：" + anomalyType);

            notificationService.sendAlertToAdmins("配送异常上报",
                    "订单 " + order.getOrderNo() + " 配送员上报异常：" + anomalyType + "，请及时处理",
                    orderId);
        }
        return Result.ok();
    }

    // ===== 管理员 =====

    @Operation(summary = "管理员-全平台订单列表")
    @GetMapping("/api/admin/orders")
    public Result<PageResult<OrderVO>> adminOrders(PageQueryDTO query) {
        return Result.ok(orderService.pageOrders(query, null, null));
    }

    @Operation(summary = "管理员-手动指派配送员")
    @PutMapping("/api/admin/orders/{id}/dispatch")
    public Result<OrderVO> adminDispatch(@PathVariable Long id,
                                          @RequestBody Map<String, Long> body) {
        return Result.ok(orderService.adminDispatch(id, body.get("driverId")));
    }

    @Operation(summary = "管理员-关闭订单")
    @PutMapping("/api/admin/orders/{id}/close")
    public Result<OrderVO> adminClose(@PathVariable Long id,
                                       @RequestBody(required = false) Map<String, String> body) {
        String reason = body != null ? body.get("reason") : "管理员关闭";
        return Result.ok(orderService.adminClose(id, reason));
    }

}
