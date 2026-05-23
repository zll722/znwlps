package com.logistics.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class VehicleVO {

    private Long id;
    private String plateNo;
    private String type;
    private BigDecimal maxLoad;
    private Integer status;
    private String remark;
    private LocalDateTime createTime;

    /** 当前绑定的配送员 ID（无绑定时为 null） */
    private Long driverId;

    /** 当前绑定的配送员姓名（无绑定时为 null） */
    private String driverName;
}
