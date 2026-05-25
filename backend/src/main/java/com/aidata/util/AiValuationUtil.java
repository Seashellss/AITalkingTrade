package com.aidata.util;

import com.aidata.exception.BusinessException;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.TimeUnit;

@Component
public class AiValuationUtil {

    @Value("${ai.valuation.api-key}")
    private String apiKey;

    @Value("${ai.valuation.api-url}")
    private String apiUrl;

    @Value("${ai.valuation.model}")
    private String model;

    @Value("${app.mock-mode:false}")
    private Boolean mockMode;

    private final OkHttpClient httpClient = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build();

    private final Random random = new Random();

    public Map<String, Object> evaluate(String content) {
        if (Boolean.TRUE.equals(mockMode)) {
            return mockEvaluate(content);
        }
        return realEvaluate(content);
    }

    private Map<String, Object> mockEvaluate(String content) {
        int infoDensity = 50 + random.nextInt(41);
        int logic = 50 + random.nextInt(41);
        int professional = 40 + random.nextInt(51);
        int innovation = 40 + random.nextInt(51);
        int completeness = 50 + random.nextInt(41);
        int total = (infoDensity + logic + professional + innovation + completeness) / 5;

        double estimatedPrice = Math.round(total * 0.15 * 100.0) / 100.0;
        if (estimatedPrice < 1.0) {
            estimatedPrice = 1.0;
        }

        Map<String, Object> result = new HashMap<>();
        result.put("infoDensityScore", infoDensity);
        result.put("logicScore", logic);
        result.put("professionalScore", professional);
        result.put("innovationScore", innovation);
        result.put("completenessScore", completeness);
        result.put("totalScore", total);
        result.put("estimatedPrice", estimatedPrice);
        result.put("evaluationSummary", "模拟估值结果，可用于开发联调");
        return result;
    }

    private Map<String, Object> realEvaluate(String content) {
        JSONObject requestBody = new JSONObject();
        requestBody.put("model", model);

        JSONArray messages = new JSONArray();
        JSONObject systemMsg = new JSONObject();
        systemMsg.put("role", "system");
        systemMsg.put("content", "你是一位专业的对话数据质量评估专家。请根据用户提供的 AI 对话记录打分，并严格返回 JSON。");

        JSONObject userMsg = new JSONObject();
        userMsg.put("role", "user");
        userMsg.put("content", buildPrompt(content));

        messages.add(systemMsg);
        messages.add(userMsg);

        requestBody.put("messages", messages);
        requestBody.put("temperature", 0.3);
        requestBody.put("max_tokens", 1024);

        Request request = new Request.Builder()
                .url(apiUrl)
                .post(RequestBody.create(requestBody.toJSONString(), MediaType.parse("application/json")))
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .build();

        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                throw new BusinessException("AI 估值接口请求失败: " + response.code());
            }

            String body = response.body().string();
            JSONObject json = JSON.parseObject(body);
            String aiContent = json.getJSONArray("choices")
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .getString("content");
            return parseAiResult(aiContent);
        } catch (IOException e) {
            throw new BusinessException("AI 估值请求异常: " + e.getMessage(), e);
        }
    }

    private String buildPrompt(String content) {
        String safeContent = content == null ? "" : content;
        String truncatedContent = safeContent.substring(0, Math.min(safeContent.length(), 3000));

        return """
                请对以下 AI 对话记录进行质量评估，并从以下 5 个维度给出 0-100 的整数评分，同时给出预估价格（元）。
                评分维度：
                1. infoDensityScore: 信息密度
                2. logicScore: 逻辑连贯性
                3. professionalScore: 领域专业度
                4. innovationScore: 创新性
                5. completenessScore: 完整性

                对话内容：
                """ + truncatedContent + """

                请严格按以下 JSON 格式返回，不要包含任何额外说明：
                {"infoDensityScore":75,"logicScore":80,"professionalScore":70,"innovationScore":65,"completenessScore":85,"totalScore":75,"estimatedPrice":12.5,"evaluationSummary":"简短评价"}
                """;
    }

    private Map<String, Object> parseAiResult(String aiContent) {
        String normalized = aiContent == null ? "" : aiContent.trim();
        if (normalized.startsWith("```json")) {
            normalized = normalized.substring(7);
        }
        if (normalized.startsWith("```")) {
            normalized = normalized.substring(3);
        }
        if (normalized.endsWith("```")) {
            normalized = normalized.substring(0, normalized.length() - 3);
        }
        normalized = normalized.trim();

        JSONObject json = JSON.parseObject(normalized);
        Map<String, Object> result = new HashMap<>();
        result.put("infoDensityScore", json.getIntValue("infoDensityScore", 50));
        result.put("logicScore", json.getIntValue("logicScore", 50));
        result.put("professionalScore", json.getIntValue("professionalScore", 50));
        result.put("innovationScore", json.getIntValue("innovationScore", 50));
        result.put("completenessScore", json.getIntValue("completenessScore", 50));
        result.put("totalScore", json.getIntValue("totalScore", 50));
        Double price = json.getDouble("estimatedPrice");
        result.put("estimatedPrice", price != null ? price : 1.0);
        result.put("evaluationSummary", json.getString("evaluationSummary"));
        return result;
    }
}
