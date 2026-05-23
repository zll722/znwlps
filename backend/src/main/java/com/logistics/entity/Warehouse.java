package com.logistics.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("t_warehouse")
public class Warehouse {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;
    private String address;
    private BigDecimal lat;
    private BigDecimal lng;
    private Integer capacity;
    private String manager;
    private String phone;
    private Integer status;
    /** 仓库类型：0=普通仓 1=冷藏仓 2=大件仓 3=医药仓 */
    private Integer type;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;
}
