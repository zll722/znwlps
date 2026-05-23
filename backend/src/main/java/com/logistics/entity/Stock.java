package com.logistics.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("t_stock")
public class Stock {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long warehouseId;
    private Long orderId;
    private String itemName;
    private Integer quantity;
    private Integer status;
    private LocalDateTime inTime;
    private LocalDateTime outTime;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
