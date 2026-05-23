package com.logistics.service;

public interface DispatchService {
    /**
     * 执行派单逻辑。
     * @return true=派单成功，false=派单失败（无可用配送员或规则不满足）
     */
    boolean dispatchOrder(Long orderId);
    void autoDispatchPendingOrders();
    void checkAnomalyOrders();
}
