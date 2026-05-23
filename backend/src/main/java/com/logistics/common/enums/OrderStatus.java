package com.logistics.common.enums;

public enum OrderStatus {
    PENDING_PAY(0, "待支付"),
    PENDING_ACCEPT(1, "待接单"),
    ACCEPTED(2, "已接单"),
    PICKING(3, "取件中"),
    DELIVERING(4, "配送中"),
    FINISHED(5, "已签收"),
    CANCELLED(6, "已取消"),
    ANOMALY(7, "异常"),
    DELIVERED(8, "待签收");

    private final int code;
    private final String desc;

    OrderStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public int getCode() { return code; }
    public String getDesc() { return desc; }
}
