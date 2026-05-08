package com.aidata.util;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import okhttp3.*;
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
        if (estimatedPrice < 1.0) estimatedPrice = 1.0;

        Map<String, Object> result = new HashMap<>();
        result.put("infoDensityScore", infoDensity);
        result.put("logicScore", logic);
        result.put("professionalScore", professional);
        result.put("innovationScore", innovation);
        result.put("completenessScore", completeness);
        result.put("totalScore", total);
        result.put("estimatedPrice", estimatedPrice);
        return result;
    }

    private Map<String, Object> realEvaluate(String content) {
        String prompt = buildPrompt(content);
        JSONObject requestBody = new JSONObject();
        requestBody.put("model", model);
        JSONArray messages = new JSONArray();
        JSONObject systemMsg = new JSONObject();
        systemMsg.put("role", "system");
        systemMsg.put("content", "你是一个专业的对话数据质量评估专家。请对用户提供的AI对话记录进行多维度评分，并以严格的JSON格式返回结果。");
        JSONObject userMsg = new JSONObject();
        userMsg.put("role", "user");
        userMsg.put("content", prompt);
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
                throw new RuntimeException("AI估值接口请求失败: " + response.code());
            }
            String body = response.body().string();
            JSONObject json = JSON.parseObject(body);
            String aiContent = json.getJSONArray("choices")
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .getString("content");
            return parseAiResult(aiContent);
        } catch (IOException e) {
            throw new RuntimeException("AI估值请求异常: " + e.getMessage());
        }
    }

    private String buildPrompt(String content) {
        return "请对以下AI对话记录进行质量评估，从以下5个维度给出0-100的整数评分，并给出预估价格（元）。\n" +
                "评分维度：\n" +
                "1. infoDensityScore: 信息密度（单位内容的信息量）\n" +
                "2. logicScore: 逻辑连贯性（问题-推理-结论链条是否清晰）\n" +
                "3. professionalScore: 领域专业度（是否涉及代码、学术、商业等专业内容）\n" +
                "4. innovationScore: 创新性（是否有非常规的提问角度或解决方案）\n" +
                "5. completenessScore: 完整性（是否有明确的开头和收尾）\n" +
                "\n对话内容：\n" +
                content.substring(0, Math.min(content.length(), 3000)) +
                "\n\n请严格按以下JSON格式返回，不要包含任何其他内容：\n" +
                "{\"infoDensityScore\":75,\"logicScore\":80,\"professionalScore\":70,\"innovationScore\":65,\"completenessScore\":85,\"totalScore\":75,\"estimatedPrice\":12.5,\"evaluationSummary\":\"简短评价\"}";
    }

    private Map<String, Object> parseAiResult(String aiContent) {
        aiContent = aiContent.trim();
        if (aiContent.startsWith("```json")) {
            aiContent = aiContent.substring(7);
        }
        if (aiContent.startsWith("```")) {
            aiContent = aiContent.substring(3);
        }
        if (aiContent.endsWith("```")) {
            aiContent = aiContent.substring(0, aiContent.length() - 3);
        }
        aiContent = aiContent.trim();
        JSONObject json = JSON.parseObject(aiContent);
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
