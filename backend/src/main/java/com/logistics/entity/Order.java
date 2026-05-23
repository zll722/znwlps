package com.logistics.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("t_order")
public class Order {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String orderNo;
    private Long userId;
    private Long driverId;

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
    private Integer payStatus;
    private LocalDateTime payTime;
    private LocalDateTime pickTime;
    private LocalDateTime deliverTime;
    private LocalDateTime finishTime;
    private String cancelReason;
    private String qrCode;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;
}
