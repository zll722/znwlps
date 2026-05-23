package com.logistics.util;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.alibaba.fastjson2.JSONPath;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Slf4j
@Component
public class ZhipuAiUtil {

    @Value("${zhipu.api.key}")
    private String apiKey;

    @Value("${zhipu.api.url}")
    private String apiUrl;

    @Value("${zhipu.api.model}")
    private String model;

    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build();

    private static final MediaType JSON_TYPE = MediaType.parse("application/json; charset=utf-8");

    /**
     * 调用智谱清言 GLM API
     */
    public String chat(String systemPrompt, String userPrompt) {
        JSONObject body = new JSONObject();
        body.put("model", model);
        body.put("temperature", 0.7);
        body.put("max_tokens", 1024);

        JSONArray messages = new JSONArray();

        JSONObject sysMsg = new JSONObject();
        sysMsg.put("role", "system");
        sysMsg.put("content", systemPrompt);
        messages.add(sysMsg);

        JSONObject userMsg = new JSONObject();
        userMsg.put("role", "user");
        userMsg.put("content", userPrompt);
        messages.add(userMsg);

        body.put("messages", messages);

        Request request = new Request.Builder()
                .url(apiUrl)
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .post(RequestBody.create(body.toJSONString(), JSON_TYPE))
                .build();

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                String errBody = response.body() != null ? response.body().string() : "unknown";
                log.error("智谱清言 API 返回错误: {} - {}", response.code(), errBody);
                throw new RuntimeException("智谱清言 API 调用失败: " + response.code());
            }
            String responseBody = response.body().string();
            log.debug("智谱清言响应: {}", responseBody);
            Object content = JSONPath.eval(JSON.parseObject(responseBody), "$.choices[0].message.content");
            return content != null ? content.toString() : "";
        } catch (Exception e) {
            log.error("智谱清言 API 调用异常: ", e);
            return "AI分析服务暂时不可用";
        }
    }

    /**
     * 智能派单建议
     */
    public String getDispatchAdvice(String orderInfo, String candidateDriversInfo) {
        String systemPrompt = "你是一个物流配送调度AI助手。根据订单信息和候选配送员信息，" +
                "推荐最合适的配送员。只返回JSON格式：{\"driver_id\": 123, \"reason\": \"推荐理由\"}";
        String userPrompt = "订单信息：" + orderInfo + "\n候选配送员：\n" + candidateDriversInfo + "\n请推荐最合适的配送员。";
        return chat(systemPrompt, userPrompt);
    }

    /**
     * 异常原因分析
     */
    public String analyzeAnomaly(String anomalyInfo) {
        String systemPrompt = "你是物流配送异常分析助手。根据异常信息，分析原因并给出处理建议。" +
                "返回JSON格式：{\"cause\": \"原因分析\", \"suggestion\": \"处理建议\"}";
        String userPrompt = "异常信息：" + anomalyInfo + "\n请分析原因和处理建议。";
        return chat(systemPrompt, userPrompt);
    }

    /**
     * 订单量预测
     */
    public String forecastOrders(String historicalData) {
        String systemPrompt = "你是物流数据分析师。根据历史订单数据预测未来订单量趋势。" +
                "返回JSON格式：{\"forecast\": [{\"period\": \"时段\", \"predicted_count\": 数字, \"trend\": \"趋势描述\"}], " +
                "\"summary\": \"整体趋势总结\"}";
        String userPrompt = "历史订单数据（近30天各时段统计）：\n" + historicalData + "\n请预测明日各时段订单量。";
        return chat(systemPrompt, userPrompt);
    }
}
