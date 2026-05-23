package com.logistics.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 配送员端"附近可接订单"视图对象
 */
@Data
public class NearbyOrderVO {

    private Long id;
    private String orderNo;
    private String senderAddress;
    private String receiverAddress;
    private BigDecimal weight;
    private BigDecimal price;
    private String itemType;
    private BigDecimal senderLat;
    private BigDecimal senderLng;
    private BigDecimal receiverLat;
    private BigDecimal receiverLng;
    /** 配送员当前位置到取件点的距离（km） */
    private BigDecimal distanceKm;
    /** 预估收益（price * 0.8） */
    private BigDecimal earnings;
    /** 订单所需车辆类型 */
    private String requiredVehicleType;
}
