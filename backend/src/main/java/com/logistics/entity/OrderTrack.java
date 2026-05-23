package com.logistics.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("t_order_track")
public class OrderTrack {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long orderId;
    private Long driverId;
    private BigDecimal lat;
    private BigDecimal lng;
    private BigDecimal speed;
    private String remark;
    private LocalDateTime trackTime;
}
