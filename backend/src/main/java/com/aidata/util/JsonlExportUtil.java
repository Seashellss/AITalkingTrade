package com.aidata.util;

import com.aidata.entity.Conversation;
import com.aidata.entity.ConversationRound;
import com.aidata.entity.ValuationResult;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class JsonlExportUtil {

    private static final DateTimeFormatter ISO_INSTANT_FORMATTER = DateTimeFormatter.ISO_INSTANT;

    private static final Map<String, List<String>> DOMAIN_KEYWORDS = new LinkedHashMap<>();

    static {
        DOMAIN_KEYWORDS.put("git", Arrays.asList("git", "commit", "branch", "merge", "rebase", "ssh", "clone", "push", "pull", "remote"));
        DOMAIN_KEYWORDS.put("sql", Arrays.asList("sql", "mysql", "postgres", "select", "insert", "update", "delete", "join", "索引", "事务", "数据库"));
        DOMAIN_KEYWORDS.put("coding", Arrays.asList("java", "python", "javascript", "typescript", "代码", "函数", "接口", "class", "bug", "编程"));
        DOMAIN_KEYWORDS.put("product", Arrays.asList("产品", "需求", "roadmap", "用户故事", "体验", "增长", "转化"));
        DOMAIN_KEYWORDS.put("marketing", Arrays.asList("营销", "广告", "投放", "campaign", "seo", "文案", "品牌"));
    }

    private JsonlExportUtil() {
    }

    public static String buildLine(Conversation conversation,
                                   List<ConversationRound> rounds,
                                   ValuationResult valuationResult,
                                   Boolean authorizeForSale) {
        JSONObject record = new JSONObject();
        JSONArray messages = new JSONArray();

        List<ConversationRound> safeRounds = rounds == null ? List.of() : rounds;
        if (safeRounds.isEmpty()) {
            messages.add(buildFallbackMessage(conversation));
        } else {
            for (ConversationRound round : safeRounds) {
                messages.add(buildMessage(conversation, round));
            }
        }

        String combinedContent = safeRounds.isEmpty()
                ? safeText(conversation.getDesensitizedContent())
                : safeRounds.stream()
                .map(ConversationRound::getContent)
                .map(DesensitizationUtil::desensitize)
                .reduce("", (left, right) -> left.isEmpty() ? right : left + "\n" + right);

        JSONObject metadata = new JSONObject();
        metadata.put("language", inferLanguage(combinedContent));
        metadata.put("domain", inferDomain(combinedContent, conversation.getTitle()));
        metadata.put("quality_score", calculateQualityScore(valuationResult));
        metadata.put("authorized_for_sale", Boolean.TRUE.equals(authorizeForSale));

        record.put("conversation_id", "conversation_" + conversation.getId());
        record.put("messages", messages);
        record.put("metadata", metadata);
        return JSON.toJSONString(record);
    }

    private static JSONObject buildFallbackMessage(Conversation conversation) {
        JSONObject message = new JSONObject();
        message.put("role", "user");
        message.put("content", safeText(conversation.getDesensitizedContent()));
        message.put("timestamp", formatTimestamp(conversation.getCreatedAt()));
        return message;
    }

    private static JSONObject buildMessage(Conversation conversation, ConversationRound round) {
        JSONObject message = new JSONObject();
        message.put("role", normalizeRole(round.getRole()));
        message.put("content", DesensitizationUtil.desensitize(safeText(round.getContent())));
        message.put("timestamp", resolveTimestamp(conversation, round));
        return message;
    }

    private static String resolveTimestamp(Conversation conversation, ConversationRound round) {
        LocalDateTime baseTime = round.getCreatedAt() != null ? round.getCreatedAt() : conversation.getCreatedAt();
        if (baseTime == null) {
            baseTime = LocalDateTime.now();
        }
        int offsetSeconds = round.getRoundNo() != null && round.getRoundNo() > 0 ? round.getRoundNo() - 1 : 0;
        return formatTimestamp(baseTime.plusSeconds(offsetSeconds));
    }

    private static String formatTimestamp(LocalDateTime localDateTime) {
        LocalDateTime safeTime = localDateTime != null ? localDateTime : LocalDateTime.now();
        return ISO_INSTANT_FORMATTER.format(safeTime.toInstant(ZoneOffset.UTC));
    }

    private static String normalizeRole(String role) {
        if (role == null) {
            return "user";
        }
        String normalized = role.trim().toLowerCase();
        if ("assistant".equals(normalized) || "system".equals(normalized) || "user".equals(normalized)) {
            return normalized;
        }
        return "user";
    }

    private static String inferLanguage(String content) {
        long chineseCount = content.chars().filter(code -> code >= 0x4E00 && code <= 0x9FFF).count();
        long englishCount = content.chars().filter(code -> (code >= 'a' && code <= 'z') || (code >= 'A' && code <= 'Z')).count();

        if (chineseCount == 0 && englishCount == 0) {
            return "unknown";
        }
        if (chineseCount > 0 && englishCount > 0) {
            return chineseCount >= englishCount ? "zh" : "en";
        }
        return chineseCount > 0 ? "zh" : "en";
    }

    private static String inferDomain(String content, String title) {
        String source = (safeText(title) + "\n" + safeText(content)).toLowerCase();
        for (Map.Entry<String, List<String>> entry : DOMAIN_KEYWORDS.entrySet()) {
            for (String keyword : entry.getValue()) {
                if (source.contains(keyword.toLowerCase())) {
                    return entry.getKey();
                }
            }
        }
        return "general";
    }

    private static Double calculateQualityScore(ValuationResult valuationResult) {
        if (valuationResult == null || valuationResult.getTotalScore() == null) {
            return 0.0D;
        }
        BigDecimal score = BigDecimal.valueOf(valuationResult.getTotalScore())
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        return score.doubleValue();
    }

    private static String safeText(String value) {
        return value == null ? "" : value;
    }
}
