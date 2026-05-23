package com.logistics.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("t_vehicle_driver")
public class VehicleDriver {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long vehicleId;
    private Long driverId;
    private LocalDateTime bindTime;
    private LocalDateTime unbindTime;
    private Integer status;
}
