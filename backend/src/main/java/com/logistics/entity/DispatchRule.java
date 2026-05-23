package com.logistics.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("t_dispatch_rule")
public class DispatchRule {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String ruleName;
    private Integer strategy;
    private BigDecimal maxDistKm;
    private Integer timeoutMin;
    private Integer retryCount;
    private Integer isActive;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
