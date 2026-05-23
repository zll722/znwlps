package com.logistics.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("t_dispatch_log")
public class DispatchLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long orderId;
    private Long driverId;
    private Long ruleId;
    private Integer strategy;
    private Integer result;
    private String failReason;
    private String aiAdvice;
    private Integer retryTimes;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
