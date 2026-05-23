package com.logistics.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 派单记录展示 VO，关联订单号与配送员姓名
 */
@Data
public class DispatchLogVO {

    private Long id;
    private Long orderId;
    private String orderNo;
    private Long driverId;
    private String driverName;
    private Integer strategy;
    private Integer result;
    private String failReason;
    private String aiAdvice;
    private Integer retryTimes;
    private LocalDateTime createTime;
}
