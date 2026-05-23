package com.logistics.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.logistics.common.Result;
import com.logistics.entity.Anomaly;
import com.logistics.mapper.AnomalyMapper;
import com.logistics.mapper.OrderMapper;
import com.logistics.service.NotificationService;
import com.logistics.util.ZhipuAiUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Tag(name = "AI功能接口")
@RestController
@RequestMapping("/api/admin/ai")
@RequiredArgsConstructor
public class AiController {

    private final ZhipuAiUtil zhipuAiUtil;
    private final OrderMapper orderMapper;
    private final AnomalyMapper anomalyMapper;
    private final NotificationService notificationService;

    @Operation(summary = "获取订单量预测报告")
    @GetMapping("/forecast")
    public Result<String> getForecast(@RequestParam(defaultValue = "30") int days) {
        List<Map<String, Object>> hourlyData = orderMapper.selectHourlyOrderCount(days);
        List<Map<String, Object>> dailyData = orderMapper.selectDailyOrderCount(days);

        String histData = "近" + days + "天每日订单量：\n"
                + dailyData.stream().map(m -> m.get("date") + "：" + m.get("count") + "单")
                           .collect(Collectors.joining("\n"))
                + "\n\n各时段平均订单量：\n"
                + hourlyData.stream().map(m -> m.get("hour") + "时：" + m.get("count") + "单")
                            .collect(Collectors.joining("\n"));

        String result = zhipuAiUtil.forecastOrders(histData);
        return Result.ok(result);
    }

    @Operation(summary = "触发异常AI分析")
    @PostMapping("/anomaly-analysis/{anomalyId}")
    public Result<String> analyzeAnomaly(@PathVariable Long anomalyId) {
        Anomaly anomaly = anomalyMapper.selectById(anomalyId);
        if (anomaly == null) return Result.fail("异常记录不存在");

        String info = String.format("异常类型：%s，描述：%s，时间：%s",
                anomaly.getAnomalyType(), anomaly.getDescription(), anomaly.getCreateTime());
        String analysis = zhipuAiUtil.analyzeAnomaly(info);

        anomaly.setAiAnalysis(analysis);
        anomalyMapper.updateById(anomaly);
        return Result.ok(analysis);
    }

    @Operation(summary = "获取AI派单建议")
    @PostMapping("/dispatch-advice")
    public Result<String> getDispatchAdvice(@RequestBody Map<String, String> body) {
        String orderInfo = body.get("orderInfo");
        String candidatesInfo = body.get("candidatesInfo");
        return Result.ok(zhipuAiUtil.getDispatchAdvice(orderInfo, candidatesInfo));
    }

    @Operation(summary = "异常上报列表（管理员查看）")
    @GetMapping("/anomalies")
    public Result<List<Anomaly>> listAnomalies(@RequestParam(required = false) Integer status) {
        return Result.ok(anomalyMapper.selectList(new LambdaQueryWrapper<Anomaly>()
                .eq(status != null, Anomaly::getStatus, status)
                .orderByDesc(Anomaly::getCreateTime)));
    }

    @Operation(summary = "处理异常")
    @PutMapping("/anomalies/{id}/handle")
    public Result<Void> handleAnomaly(@PathVariable Long id,
                                       @RequestBody Map<String, String> body) {
        Anomaly anomaly = anomalyMapper.selectById(id);
        if (anomaly == null) return Result.fail("异常记录不存在");
        anomaly.setStatus(1);
        anomaly.setHandleResult(body.get("handleResult"));
        anomaly.setHandler(body.get("handler"));
        anomaly.setHandleTime(java.time.LocalDateTime.now());
        anomalyMapper.updateById(anomaly);
        return Result.ok();
    }
}
