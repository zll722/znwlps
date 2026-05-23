package com.logistics.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.logistics.common.Result;
import com.logistics.common.enums.OrderStatus;
import com.logistics.entity.DriverInfo;
import com.logistics.entity.Order;
import com.logistics.entity.User;
import com.logistics.mapper.*;
import com.logistics.security.LoginUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

@Tag(name = "统计报表")
@RestController
@RequiredArgsConstructor
public class StatController {

    private final OrderMapper orderMapper;
    private final UserMapper userMapper;
    private final DriverInfoMapper driverInfoMapper;
    private final ReviewMapper reviewMapper;

    @Operation(summary = "管理员-仪表盘概览")
    @GetMapping("/api/admin/stat/overview")
    public Result<Map<String, Object>> overview() {
        long totalOrders = orderMapper.selectCount(new LambdaQueryWrapper<Order>().eq(Order::getDeleted, 0));
        long todayOrders = orderMapper.selectCount(new LambdaQueryWrapper<Order>()
                .eq(Order::getDeleted, 0)
                .ge(Order::getCreateTime, java.time.LocalDate.now().atStartOfDay()));
        long finishedOrders = orderMapper.selectCount(new LambdaQueryWrapper<Order>()
                .eq(Order::getStatus, OrderStatus.FINISHED.getCode()));
        long anomalyOrders = orderMapper.selectCount(new LambdaQueryWrapper<Order>()
                .eq(Order::getStatus, OrderStatus.ANOMALY.getCode()));
        long onlineDrivers = driverInfoMapper.selectCount(new LambdaQueryWrapper<DriverInfo>()
                .eq(DriverInfo::getOnlineStatus, 1));
        long totalUsers = userMapper.selectCount(new LambdaQueryWrapper<User>()
                .eq(User::getRole, 2).eq(User::getStatus, 1));

        double finishRate = totalOrders > 0
                ? BigDecimal.valueOf(finishedOrders * 100.0 / totalOrders).setScale(1, RoundingMode.HALF_UP).doubleValue()
                : 0;

        BigDecimal totalRevenue = orderMapper.selectList(new LambdaQueryWrapper<Order>()
                .eq(Order::getPayStatus, 1)).stream()
                .map(o -> o.getPrice() != null ? o.getPrice() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("totalOrders", totalOrders);
        data.put("todayOrders", todayOrders);
        data.put("finishedOrders", finishedOrders);
        data.put("anomalyOrders", anomalyOrders);
        data.put("onlineDrivers", onlineDrivers);
        data.put("totalUsers", totalUsers);
        data.put("finishRate", finishRate);
        data.put("totalRevenue", totalRevenue);
        return Result.ok(data);
    }

    @Operation(summary = "管理员-订单量统计")
    @GetMapping("/api/admin/stat/orders")
    public Result<Map<String, Object>> orderStat(@RequestParam(defaultValue = "7") int days) {
        List<Map<String, Object>> dailyData = orderMapper.selectDailyOrderCount(days);
        Map<String, Object> data = new HashMap<>();
        data.put("dailyOrders", dailyData);
        data.put("hourlyOrders", orderMapper.selectHourlyOrderCount(days));
        return Result.ok(data);
    }

    @Operation(summary = "管理员-配送员业绩排行")
    @GetMapping("/api/admin/stat/drivers")
    public Result<List<Map<String, Object>>> driverRank(@RequestParam(defaultValue = "10") int limit) {
        List<Map<String, Object>> rankData = driverInfoMapper.selectList(
                new LambdaQueryWrapper<DriverInfo>().orderByDesc(DriverInfo::getTotalOrders)
                        .last("LIMIT " + limit))
                .stream().map(d -> {
                    User u = userMapper.selectById(d.getUserId());
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("driverId", d.getUserId());
                    m.put("driverName", u != null ? u.getRealName() : "");
                    m.put("totalOrders", d.getTotalOrders());
                    m.put("rating", d.getRating());
                    m.put("onlineStatus", d.getOnlineStatus());
                    return m;
                }).collect(Collectors.toList());
        return Result.ok(rankData);
    }

    @Operation(summary = "管理员-营收统计")
    @GetMapping("/api/admin/stat/revenue")
    public Result<Map<String, Object>> revenueStat(@RequestParam(defaultValue = "30") int days) {
        List<Order> paidOrders = orderMapper.selectList(new LambdaQueryWrapper<Order>()
                .eq(Order::getPayStatus, 1)
                .ge(Order::getPayTime, java.time.LocalDateTime.now().minusDays(days)));

        BigDecimal total = paidOrders.stream()
                .map(o -> o.getPrice() != null ? o.getPrice() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, Object> data = new HashMap<>();
        data.put("totalRevenue", total);
        data.put("orderCount", paidOrders.size());
        data.put("avgPrice", paidOrders.isEmpty() ? 0 :
                total.divide(BigDecimal.valueOf(paidOrders.size()), 2, RoundingMode.HALF_UP));
        return Result.ok(data);
    }

    @Operation(summary = "管理员-热力图数据（配送员位置）")
    @GetMapping("/api/admin/stat/heatmap")
    public Result<List<Map<String, Object>>> heatmap() {
        List<Map<String, Object>> points = driverInfoMapper.selectList(
                new LambdaQueryWrapper<DriverInfo>()
                        .isNotNull(DriverInfo::getCurrentLat)
                        .isNotNull(DriverInfo::getCurrentLng))
                .stream().map(d -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("lat", d.getCurrentLat());
                    m.put("lng", d.getCurrentLng());
                    m.put("weight", 1);
                    return m;
                }).collect(Collectors.toList());
        return Result.ok(points);
    }

    @Operation(summary = "配送员-个人业绩")
    @GetMapping("/api/driver/stat/performance")
    public Result<Map<String, Object>> driverPerformance(@AuthenticationPrincipal LoginUser loginUser) {
        DriverInfo info = driverInfoMapper.selectOne(new LambdaQueryWrapper<DriverInfo>()
                .eq(DriverInfo::getUserId, loginUser.getUserId()));

        long totalFinished = orderMapper.selectCount(new LambdaQueryWrapper<Order>()
                .eq(Order::getDriverId, loginUser.getUserId())
                .eq(Order::getStatus, OrderStatus.FINISHED.getCode()));
        long todayFinished = orderMapper.selectCount(new LambdaQueryWrapper<Order>()
                .eq(Order::getDriverId, loginUser.getUserId())
                .eq(Order::getStatus, OrderStatus.FINISHED.getCode())
                .ge(Order::getFinishTime, java.time.LocalDate.now().atStartOfDay()));

        BigDecimal income = orderMapper.selectList(new LambdaQueryWrapper<Order>()
                .eq(Order::getDriverId, loginUser.getUserId())
                .eq(Order::getStatus, OrderStatus.FINISHED.getCode())).stream()
                .map(o -> o.getPrice() != null
                        ? o.getPrice().multiply(new BigDecimal("0.8")) : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("totalOrders", totalFinished);
        data.put("todayOrders", todayFinished);
        data.put("rating", info != null ? info.getRating() : 5.0);
        data.put("totalIncome", income);
        data.put("recentReviews", reviewMapper.selectList(new LambdaQueryWrapper<com.logistics.entity.Review>()
                .eq(com.logistics.entity.Review::getDriverId, loginUser.getUserId())
                .orderByDesc(com.logistics.entity.Review::getCreateTime)
                .last("LIMIT 10")));
        return Result.ok(data);
    }
}
