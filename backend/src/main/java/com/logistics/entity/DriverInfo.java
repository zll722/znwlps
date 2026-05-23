package com.logistics.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("t_driver_info")
public class DriverInfo {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;
    private String idCard;
    private String idCardFront;
    private String idCardBack;
    private Integer authStatus;
    private String authRemark;
    private String workArea;
    private Integer onlineStatus;
    private BigDecimal currentLat;
    private BigDecimal currentLng;
    private LocalDateTime locationTime;
    private BigDecimal rating;
    private Integer totalOrders;
    private Integer todayOrders;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
