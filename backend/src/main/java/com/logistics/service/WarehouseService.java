package com.logistics.service;

import com.logistics.entity.Stock;
import com.logistics.entity.Warehouse;

import java.math.BigDecimal;

/**
 * 仓储服务：负责订单与仓库的入库/出库联动
 */
public interface WarehouseService {

    /**
     * 查找距指定坐标最近的指定类型启用仓库
     * @param lat           纬度
     * @param lng           经度
     * @param warehouseType 仓库类型（0普通/1冷藏/2大件/3医药）
     * @return 最近的匹配仓库，无匹配时返回 null
     */
    Warehouse findNearestWarehouse(BigDecimal lat, BigDecimal lng, int warehouseType);

    /**
     * 取件入库：在 t_stock 写入在库记录，在 t_inout_record 写入入库流水
     * @param orderId     订单ID
     * @param warehouseId 仓库ID
     * @param itemName    物品描述
     * @param operator    操作人（配送员真实姓名）
     * @return 仓库名称，供生成轨迹文本使用
     */
    String stockIn(Long orderId, Long warehouseId, String itemName, String operator);

    /**
     * 开始派送出库：更新 t_stock.status=0 并记录出库时间，写入出库流水
     * @param orderId  订单ID
     * @param operator 操作人（配送员真实姓名）
     */
    void stockOut(Long orderId, String operator);

    /**
     * 查询订单当前的在库记录（status=1）
     * @param orderId 订单ID
     * @return 在库记录，不存在时返回 null
     */
    Stock findInStockByOrderId(Long orderId);
}
