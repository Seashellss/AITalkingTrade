package com.aidata.util;

import com.aidata.parser.ConversationTextUtil;
import com.aidata.parser.ConversationTurn;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import org.springframework.util.StringUtils;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class StructuredConversationDocumentUtil {

    private static final Set<String> USER_ROLE_LABELS = Set.of("user", "human", "question", "q", "用户", "提问");
    private static final Set<String> SYSTEM_ROLE_LABELS = Set.of("system", "prompt", "系统");
    private static final Set<String> ASSISTANT_ROLE_LABELS = Set.of(
            "assistant", "ai", "answer", "a", "bot", "助手", "回答"
    );
    private static final Set<String> ASSISTANT_PLATFORM_PREFIXES = Set.of(
            "chatgpt", "gpt", "claude", "deepseek", "gemini", "copilot",
            "kimi", "doubao", "tongyi", "yuanbao", "wenxin", "spark", "zhipu"
    );

    private StructuredConversationDocumentUtil() {
    }

    public static String toCanonicalTranscript(String content, String aiPlatform) {
        List<ConversationTurn> turns = extractTurns(content, aiPlatform);
        return turns.isEmpty() ? "" : ConversationTextUtil.toCanonicalTranscript(turns);
    }

    public static List<ConversationTurn> extractTurns(String content, String aiPlatform) {
        List<ConversationTurn> structuredTurns = extractFromStructuredJson(content, aiPlatform);
        if (!structuredTurns.isEmpty()) {
            return mergeAdjacentTurns(structuredTurns);
        }

        List<ConversationTurn> jsonlTurns = extractFromJsonl(content, aiPlatform);
        if (!jsonlTurns.isEmpty()) {
            return mergeAdjacentTurns(jsonlTurns);
        }

        return List.of();
    }

    private static List<ConversationTurn> extractFromStructuredJson(String content, String aiPlatform) {
        String trimmedContent = ConversationTextUtil.normalize(content);
        if (!StringUtils.hasText(trimmedContent)
                || (!trimmedContent.startsWith("{") && !trimmedContent.startsWith("["))) {
            return List.of();
        }

        try {
            Object parsed = JSON.parse(trimmedContent);
            return extractTurnsFromParsedObject(parsed, aiPlatform);
        } catch (Exception ex) {
            return List.of();
        }
    }

    private static List<ConversationTurn> extractFromJsonl(String content, String aiPlatform) {
        if (!StringUtils.hasText(content)) {
            return List.of();
        }

        List<ConversationTurn> turns = new ArrayList<>();
        boolean parsedAnyJsonLine = false;

        try (BufferedReader reader = new BufferedReader(new StringReader(content))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (!StringUtils.hasText(trimmed)) {
                    continue;
                }

                Object parsed;
                try {
                    parsed = JSON.parse(trimmed);
                } catch (Exception ex) {
                    return List.of();
                }

                parsedAnyJsonLine = true;
                turns.addAll(extractTurnsFromParsedObject(parsed, aiPlatform));
            }
        } catch (IOException ex) {
            return List.of();
        }

        if (!parsedAnyJsonLine || turns.isEmpty()) {
            return List.of();
        }
        return turns;
    }

    private static List<ConversationTurn> extractTurnsFromParsedObject(Object parsed, String aiPlatform) {
        if (parsed instanceof JSONArray jsonArray) {
            return extractTurnsFromArray(jsonArray, aiPlatform);
        }
        if (!(parsed instanceof JSONObject jsonObject)) {
            return List.of();
        }

        JSONArray messages = findMessagesArray(jsonObject);
        if (messages != null && !messages.isEmpty()) {
            return extractTurnsFromArray(messages, aiPlatform);
        }

        ConversationTurn singleTurn = buildTurnFromObject(jsonObject, aiPlatform);
        return singleTurn == null ? List.of() : List.of(singleTurn);
    }

    private static JSONArray findMessagesArray(JSONObject jsonObject) {
        for (String key : List.of("messages", "items", "data")) {
            JSONArray candidate = jsonObject.getJSONArray(key);
            if (candidate != null && !candidate.isEmpty()) {
                return candidate;
            }
        }
        return null;
    }

    private static List<ConversationTurn> extractTurnsFromArray(JSONArray array, String aiPlatform) {
        List<ConversationTurn> turns = new ArrayList<>();
        for (Object item : array) {
            if (item instanceof JSONObject messageObject) {
                ConversationTurn turn = buildTurnFromObject(messageObject, aiPlatform);
                if (turn != null) {
                    turns.add(turn);
                }
            }
        }
        return turns;
    }

    private static ConversationTurn buildTurnFromObject(JSONObject messageObject, String aiPlatform) {
        String role = resolveRole(
                firstNonBlank(
                        messageObject.getString("role"),
                        messageObject.getString("speaker"),
                        messageObject.getString("author"),
                        messageObject.getString("from"),
                        messageObject.getString("type")
                ),
                aiPlatform
        );
        String content = extractMessageContent(messageObject);
        if (!StringUtils.hasText(role) || !StringUtils.hasText(content)) {
            return null;
        }
        return new ConversationTurn(role, ConversationTextUtil.normalize(content));
    }

    private static String extractMessageContent(JSONObject messageObject) {
        for (String key : List.of("content", "text", "message", "parts")) {
            String content = extractStringContent(messageObject.get(key));
            if (StringUtils.hasText(content)) {
                return content;
            }
        }
        return null;
    }

    private static String extractStringContent(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof String text) {
            return text;
        }
        if (value instanceof JSONArray jsonArray) {
            List<String> parts = new ArrayList<>();
            for (Object item : jsonArray) {
                String text = extractStringContent(item);
                if (StringUtils.hasText(text)) {
                    parts.add(text.trim());
                }
            }
            return parts.isEmpty() ? null : String.join("\n", parts);
        }
        if (value instanceof JSONObject jsonObject) {
            for (String key : List.of("text", "content", "message", "parts")) {
                String text = extractStringContent(jsonObject.get(key));
                if (StringUtils.hasText(text)) {
                    return text;
                }
            }
        }
        return null;
    }

    private static String resolveRole(String rawLabel, String aiPlatform) {
        String normalizedLabel = normalizeLabel(rawLabel);
        if (!StringUtils.hasText(normalizedLabel)) {
            return null;
        }
        if (USER_ROLE_LABELS.contains(normalizedLabel)) {
            return "user";
        }
        if (SYSTEM_ROLE_LABELS.contains(normalizedLabel)) {
            return "system";
        }
        if (ASSISTANT_ROLE_LABELS.contains(normalizedLabel)
                || startsWithAssistantPlatform(normalizedLabel)
                || matchesDynamicAssistantLabel(normalizedLabel, aiPlatform)) {
            return "assistant";
        }
        return null;
    }

    private static boolean startsWithAssistantPlatform(String normalizedLabel) {
        for (String assistantPrefix : ASSISTANT_PLATFORM_PREFIXES) {
            if (normalizedLabel.equals(assistantPrefix) || normalizedLabel.startsWith(assistantPrefix)) {
                return true;
            }
        }
        return false;
    }

    private static boolean matchesDynamicAssistantLabel(String normalizedLabel, String aiPlatform) {
        String normalizedPlatform = normalizeLabel(aiPlatform);
        if (!StringUtils.hasText(normalizedPlatform)) {
            return false;
        }
        return normalizedLabel.equals(normalizedPlatform)
                || normalizedLabel.startsWith(normalizedPlatform)
                || normalizedPlatform.startsWith(normalizedLabel);
    }

    private static String normalizeLabel(String rawLabel) {
        if (!StringUtils.hasText(rawLabel)) {
            return "";
        }
        String normalized = rawLabel.trim().toLowerCase(Locale.ROOT);
        normalized = normalized.replace("[", "")
                .replace("]", "")
                .replace("(", "")
                .replace(")", "")
                .replace(":", "")
                .replace("：", "")
                .replace("*", "")
                .replace("`", "")
                .replace("|", "")
                .replace("#", "")
                .replace("@", "")
                .replace("_", "")
                .replace("-", "")
                .replace("/", "")
                .replace("\\", "");
        return normalized.replaceAll("\\s+", "");
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (StringUtils.hasText(value)) {
                return value;
            }
        }
        return null;
    }

    private static List<ConversationTurn> mergeAdjacentTurns(List<ConversationTurn> turns) {
        List<ConversationTurn> merged = new ArrayList<>();
        for (ConversationTurn turn : turns) {
            if (!StringUtils.hasText(turn.content())) {
                continue;
            }

            if (!merged.isEmpty()) {
                ConversationTurn previous = merged.get(merged.size() - 1);
                if (previous.role().equals(turn.role())) {
                    merged.set(
                            merged.size() - 1,
                            new ConversationTurn(previous.role(), previous.content() + "\n" + turn.content())
                    );
                    continue;
                }
            }

            merged.add(turn);
        }
        return merged;
    }
}
