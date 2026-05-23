package com.logistics.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.logistics.common.PageResult;
import com.logistics.common.Result;
import com.logistics.dto.PageQueryDTO;
import com.logistics.entity.InoutRecord;
import com.logistics.entity.Order;
import com.logistics.entity.Stock;
import com.logistics.entity.Warehouse;
import com.logistics.exception.BusinessException;
import com.logistics.mapper.InoutRecordMapper;
import com.logistics.mapper.OrderMapper;
import com.logistics.mapper.StockMapper;
import com.logistics.mapper.WarehouseMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Tag(name = "仓储管理")
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class WarehouseController {

    private final WarehouseMapper warehouseMapper;
    private final StockMapper stockMapper;
    private final InoutRecordMapper inoutRecordMapper;
    private final OrderMapper orderMapper;

    @Operation(summary = "仓库列表")
    @GetMapping("/warehouses")
    public Result<PageResult<Warehouse>> listWarehouses(PageQueryDTO query) {
        Page<Warehouse> page = warehouseMapper.selectPage(
                new Page<>(query.getCurrent(), query.getSize()),
                new LambdaQueryWrapper<Warehouse>().orderByDesc(Warehouse::getCreateTime));
        return Result.ok(PageResult.of(page.getTotal(), page.getRecords(),
                page.getCurrent(), page.getSize()));
    }

    @Operation(summary = "新增仓库")
    @PostMapping("/warehouses")
    public Result<Void> addWarehouse(@RequestBody Warehouse warehouse) {
        warehouseMapper.insert(warehouse);
        return Result.ok();
    }

    @Operation(summary = "编辑仓库")
    @PutMapping("/warehouses/{id}")
    public Result<Void> updateWarehouse(@PathVariable Long id, @RequestBody Warehouse warehouse) {
        warehouse.setId(id);
        warehouseMapper.updateById(warehouse);
        return Result.ok();
    }

    @Operation(summary = "删除仓库")
    @DeleteMapping("/warehouses/{id}")
    public Result<Void> deleteWarehouse(@PathVariable Long id) {
        warehouseMapper.deleteById(id);
        return Result.ok();
    }

    @Operation(summary = "仓库库存")
    @GetMapping("/warehouses/{id}/stock")
    public Result<List<Map<String, Object>>> listStock(@PathVariable Long id) {
        List<Stock> stocks = stockMapper.selectList(
                new LambdaQueryWrapper<Stock>().eq(Stock::getWarehouseId, id)
                        .orderByDesc(Stock::getCreateTime));
        List<Map<String, Object>> result = stocks.stream().map(s -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", s.getId());
            m.put("orderId", s.getOrderId());
            Order o = s.getOrderId() != null ? orderMapper.selectById(s.getOrderId()) : null;
            m.put("orderNo", o != null ? o.getOrderNo() : "-");
            m.put("itemName", s.getItemName());
            m.put("quantity", s.getQuantity());
            m.put("status", s.getStatus());
            m.put("inTime", s.getInTime());
            m.put("outTime", s.getOutTime());
            return m;
        }).collect(Collectors.toList());
        return Result.ok(result);
    }

    @Operation(summary = "仓库当前在库订单")
    @GetMapping("/warehouses/{id}/in-stock-orders")
    public Result<List<Map<String, Object>>> listInStockOrders(@PathVariable Long id) {
        List<Stock> stocks = stockMapper.selectList(new LambdaQueryWrapper<Stock>()
                .eq(Stock::getWarehouseId, id)
                .eq(Stock::getStatus, 1)
                .orderByDesc(Stock::getInTime));
        List<Map<String, Object>> result = stocks.stream().map(s -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("stockId", s.getId());
            m.put("orderId", s.getOrderId());
            Order o = s.getOrderId() != null ? orderMapper.selectById(s.getOrderId()) : null;
            m.put("orderNo", o != null ? o.getOrderNo() : "-");
            m.put("itemName", s.getItemName());
            m.put("inTime", s.getInTime());
            return m;
        }).collect(Collectors.toList());
        return Result.ok(result);
    }

    @Operation(summary = "出入库记录")
    @GetMapping("/inout-records")
    public Result<PageResult<InoutRecord>> listInoutRecords(PageQueryDTO query,
                                                              @RequestParam(required = false) Long warehouseId) {
        LambdaQueryWrapper<InoutRecord> wrapper = new LambdaQueryWrapper<InoutRecord>()
                .eq(warehouseId != null, InoutRecord::getWarehouseId, warehouseId)
                .orderByDesc(InoutRecord::getCreateTime);
        Page<InoutRecord> page = inoutRecordMapper.selectPage(
                new Page<>(query.getCurrent(), query.getSize()), wrapper);
        return Result.ok(PageResult.of(page.getTotal(), page.getRecords(),
                page.getCurrent(), page.getSize()));
    }
}
