package com.logistics.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class OrderVO {

    private Long id;
    private String orderNo;
    private Long userId;
    private String userName;
    private Long driverId;
    private String driverName;
    private String driverPhone;
    private String driverAvatar;

    private String senderName;
    private String senderPhone;
    private String senderAddress;
    private BigDecimal senderLat;
    private BigDecimal senderLng;

    private String receiverName;
    private String receiverPhone;
    private String receiverAddress;
    private BigDecimal receiverLat;
    private BigDecimal receiverLng;

    private String itemType;
    private BigDecimal weight;
    private String volume;
    private String remark;

    private BigDecimal distanceKm;
    private BigDecimal price;
    private Integer status;
    private String statusDesc;
    private Integer payStatus;
    private LocalDateTime payTime;
    private LocalDateTime pickTime;
    private LocalDateTime deliverTime;
    private LocalDateTime finishTime;
    private String cancelReason;
    private String qrCode;
    private LocalDateTime createTime;
    private Boolean hasReviewed;
    /** 订单经过的仓库名称，null 表示未经仓库中转 */
    private String warehouseName;
}
