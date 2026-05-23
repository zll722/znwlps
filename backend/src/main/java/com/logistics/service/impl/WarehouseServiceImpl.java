package com.logistics.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.logistics.entity.InoutRecord;
import com.logistics.entity.Stock;
import com.logistics.entity.Warehouse;
import com.logistics.mapper.InoutRecordMapper;
import com.logistics.mapper.StockMapper;
import com.logistics.mapper.WarehouseMapper;
import com.logistics.service.WarehouseService;
import com.logistics.util.AmapUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 仓储服务实现：处理订单与仓库的入库/出库联动
 */
@Service
@RequiredArgsConstructor
public class WarehouseServiceImpl implements WarehouseService {

    private final WarehouseMapper warehouseMapper;
    private final StockMapper stockMapper;
    private final InoutRecordMapper inoutRecordMapper;

    @Override
    public Warehouse findNearestWarehouse(BigDecimal lat, BigDecimal lng, int warehouseType) {
        List<Warehouse> candidates = warehouseMapper.selectList(
                new LambdaQueryWrapper<Warehouse>()
                        .eq(Warehouse::getStatus, 1)
                        .eq(Warehouse::getType, warehouseType));
        if (candidates == null || candidates.isEmpty()) {
            // 无对应类型仓库时降级为普通仓
            if (warehouseType != 0) {
                candidates = warehouseMapper.selectList(
                        new LambdaQueryWrapper<Warehouse>()
                                .eq(Warehouse::getStatus, 1)
                                .eq(Warehouse::getType, 0));
            }
            if (candidates == null || candidates.isEmpty()) return null;
        }

        Warehouse nearest = null;
        double minDist = Double.MAX_VALUE;
        for (Warehouse wh : candidates) {
            if (wh.getLat() == null || wh.getLng() == null) continue;
            double dist = AmapUtil.calcDistance(
                    lat.doubleValue(), lng.doubleValue(),
                    wh.getLat().doubleValue(), wh.getLng().doubleValue());
            if (dist < minDist) {
                minDist = dist;
                nearest = wh;
            }
        }
        return nearest;
    }

    @Override
    @Transactional
    public String stockIn(Long orderId, Long warehouseId, String itemName, String operator) {
        Stock stock = new Stock();
        stock.setWarehouseId(warehouseId);
        stock.setOrderId(orderId);
        stock.setItemName(itemName);
        stock.setQuantity(1);
        stock.setStatus(1);
        stock.setInTime(LocalDateTime.now());
        stockMapper.insert(stock);

        InoutRecord rec = new InoutRecord();
        rec.setWarehouseId(warehouseId);
        rec.setOrderId(orderId);
        rec.setType(1);
        rec.setOperator(operator);
        rec.setQuantity(1);
        rec.setRemark("订单取件入库");
        inoutRecordMapper.insert(rec);

        Warehouse wh = warehouseMapper.selectById(warehouseId);
        return wh != null ? wh.getName() : "";
    }

    @Override
    @Transactional
    public void stockOut(Long orderId, String operator) {
        Stock stock = stockMapper.selectOne(new LambdaQueryWrapper<Stock>()
                .eq(Stock::getOrderId, orderId)
                .eq(Stock::getStatus, 1));
        if (stock == null) return;

        stockMapper.update(null, new LambdaUpdateWrapper<Stock>()
                .eq(Stock::getId, stock.getId())
                .set(Stock::getStatus, 0)
                .set(Stock::getOutTime, LocalDateTime.now()));

        InoutRecord rec = new InoutRecord();
        rec.setWarehouseId(stock.getWarehouseId());
        rec.setOrderId(orderId);
        rec.setType(0);
        rec.setOperator(operator);
        rec.setQuantity(1);
        rec.setRemark("订单开始派送出库");
        inoutRecordMapper.insert(rec);
    }

    @Override
    public Stock findInStockByOrderId(Long orderId) {
        return stockMapper.selectOne(new LambdaQueryWrapper<Stock>()
                .eq(Stock::getOrderId, orderId)
                .eq(Stock::getStatus, 1));
    }
}
