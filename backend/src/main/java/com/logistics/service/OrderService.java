package com.logistics.service;

import com.logistics.common.PageResult;
import com.logistics.dto.OrderCreateDTO;
import com.logistics.dto.PageQueryDTO;
import com.logistics.entity.OrderTrack;
import com.logistics.vo.NearbyOrderVO;
import com.logistics.vo.OrderVO;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public interface OrderService {

    Map<String, Object> estimate(OrderCreateDTO dto);

    OrderVO createOrder(Long userId, OrderCreateDTO dto);

    OrderVO payOrder(Long userId, Long orderId);

    OrderVO cancelOrder(Long userId, Long orderId, String reason);

    OrderVO confirmReceive(Long userId, Long orderId);

    void submitReview(Long userId, Long orderId, Integer rating, String content);

    OrderVO getOrderDetail(Long orderId);

    PageResult<OrderVO> pageOrders(PageQueryDTO query, Long userId, Long driverId);

    OrderVO driverAccept(Long driverId, Long orderId);

    /**
     * 配送员拒单：将订单的 driver_id 清空，重新进入待派单队列，并通知管理员
     * @param driverId 操作的配送员 ID
     * @param orderId  订单 ID
     * @param reason   拒单原因
     */
    OrderVO driverReject(Long driverId, Long orderId, String reason);

    OrderVO driverPickup(Long driverId, Long orderId);

    OrderVO driverStartDeliver(Long driverId, Long orderId);

    OrderVO driverFinish(Long driverId, Long orderId);

    void uploadTrack(Long orderId, Long driverId, BigDecimal lat, BigDecimal lng, String remark);

    List<OrderTrack> getTrackList(Long orderId);

    OrderVO adminDispatch(Long orderId, Long driverId);

    OrderVO adminClose(Long orderId, String reason);

    /**
     * 查询配送员附近可主动抢单的订单（状态=待接单且未被派单），仅返回与配送员车辆类型匹配的订单
     * @param driverId  配送员用户ID，用于查询其车辆类型做过滤
     * @param driverLat 配送员当前纬度
     * @param driverLng 配送员当前经度
     * @param maxDistKm 最大搜索半径（km）
     */
    List<NearbyOrderVO> findNearbyOrders(Long driverId, BigDecimal driverLat, BigDecimal driverLng, BigDecimal maxDistKm);
}
