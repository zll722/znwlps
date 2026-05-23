package com.logistics.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("t_inout_record")
public class InoutRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long warehouseId;
    private Long orderId;
    private Integer type;
    private String operator;
    private Integer quantity;
    private String remark;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
