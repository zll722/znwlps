package com.logistics.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("t_anomaly")
public class Anomaly {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long orderId;
    private Long driverId;
    private String anomalyType;
    private String description;
    private String images;
    private Integer status;
    private String handleResult;
    private String aiAnalysis;
    private LocalDateTime handleTime;
    private String handler;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
