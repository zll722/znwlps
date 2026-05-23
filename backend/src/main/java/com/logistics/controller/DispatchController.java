package com.logistics.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.logistics.common.PageResult;
import com.logistics.common.Result;
import com.logistics.dto.PageQueryDTO;
import com.logistics.entity.DispatchRule;
import com.logistics.mapper.DispatchLogMapper;
import com.logistics.mapper.DispatchRuleMapper;
import com.logistics.service.DispatchService;
import com.logistics.vo.DispatchLogVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "派单管理")
@RestController
@RequestMapping("/api/admin/dispatch")
@RequiredArgsConstructor
public class DispatchController {

    private final DispatchRuleMapper dispatchRuleMapper;
    private final DispatchLogMapper dispatchLogMapper;
    private final DispatchService dispatchService;

    @Operation(summary = "派单记录列表")
    @GetMapping("/logs")
    public Result<PageResult<DispatchLogVO>> listLogs(PageQueryDTO query) {
        Page<DispatchLogVO> page = dispatchLogMapper.selectLogPage(
                new Page<>(query.getCurrent(), query.getSize()));
        return Result.ok(PageResult.of(page.getTotal(), page.getRecords(),
                page.getCurrent(), page.getSize()));
    }

    @Operation(summary = "派单规则列表")
    @GetMapping("/rules")
    public Result<List<DispatchRule>> listRules() {
        return Result.ok(dispatchRuleMapper.selectList(null));
    }

    @Operation(summary = "更新派单规则")
    @PutMapping("/rules/{id}")
    public Result<Void> updateRule(@PathVariable Long id, @RequestBody DispatchRule rule) {
        rule.setId(id);
        dispatchRuleMapper.updateById(rule);
        return Result.ok();
    }

    @Operation(summary = "手动干预派单")
    @PostMapping("/manual/{orderId}")
    public Result<Void> manualDispatch(@PathVariable Long orderId) {
        boolean success = dispatchService.dispatchOrder(orderId);
        if (!success) {
            return Result.fail("派单失败：附近无在线配送员或订单状态不符，请检查派单规则或手动指派");
        }
        return Result.ok();
    }
}
