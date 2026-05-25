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

public final class ClaudeJsonlUtil {

    private ClaudeJsonlUtil() {
    }

    public static boolean looksLikeClaudeJsonl(String content) {
        if (!StringUtils.hasText(content)) {
            return false;
        }

        int claudeRecordCount = 0;
        int scannedLineCount = 0;
        try (BufferedReader reader = new BufferedReader(new StringReader(content))) {
            String line;
            while ((line = reader.readLine()) != null && scannedLineCount < 20) {
                String trimmed = line.trim();
                if (!StringUtils.hasText(trimmed)) {
                    continue;
                }
                scannedLineCount++;

                JSONObject record;
                try {
                    record = JSON.parseObject(trimmed);
                } catch (Exception ex) {
                    return false;
                }

                if (looksLikeClaudeRecord(record)) {
                    claudeRecordCount++;
                }
            }
        } catch (IOException ex) {
            return false;
        }

        return claudeRecordCount > 0;
    }

    public static String toCanonicalTranscript(String content) {
        List<ConversationTurn> turns = extractTextTurns(content);
        return turns.isEmpty() ? "" : ConversationTextUtil.toCanonicalTranscript(turns);
    }

    public static List<ConversationTurn> extractTextTurns(String content) {
        if (!StringUtils.hasText(content)) {
            return List.of();
        }

        List<ConversationTurn> turns = new ArrayList<>();
        int claudeRecordCount = 0;

        try (BufferedReader reader = new BufferedReader(new StringReader(content))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (!StringUtils.hasText(trimmed)) {
                    continue;
                }

                JSONObject record;
                try {
                    record = JSON.parseObject(trimmed);
                } catch (Exception ex) {
                    return List.of();
                }

                if (!looksLikeClaudeRecord(record)) {
                    continue;
                }
                claudeRecordCount++;

                JSONObject message = record.getJSONObject("message");
                if (message == null) {
                    continue;
                }

                String role = normalizeRole(message.getString("role"));
                if (role == null) {
                    continue;
                }

                for (String text : extractTextParts(message.get("content"))) {
                    String normalized = ConversationTextUtil.normalize(text);
                    if (StringUtils.hasText(normalized)) {
                        turns.add(new ConversationTurn(role, normalized));
                    }
                }
            }
        } catch (IOException ex) {
            return List.of();
        }

        if (claudeRecordCount == 0 || turns.isEmpty()) {
            return List.of();
        }
        return mergeAdjacentTurns(turns);
    }

    private static List<ConversationTurn> mergeAdjacentTurns(List<ConversationTurn> turns) {
        List<ConversationTurn> merged = new ArrayList<>();
        for (ConversationTurn turn : turns) {
            if (merged.isEmpty()) {
                merged.add(turn);
                continue;
            }

            ConversationTurn previous = merged.get(merged.size() - 1);
            if (previous.role().equals(turn.role())) {
                if (previous.content().equals(turn.content())) {
                    continue;
                }
                merged.set(
                        merged.size() - 1,
                        new ConversationTurn(previous.role(), previous.content() + "\n" + turn.content())
                );
                continue;
            }

            merged.add(turn);
        }
        return merged;
    }

    private static boolean looksLikeClaudeRecord(JSONObject record) {
        if (record == null) {
            return false;
        }

        if (record.containsKey("message") && record.containsKey("type") && record.containsKey("timestamp")) {
            return true;
        }

        return StringUtils.hasText(record.getString("sessionId"))
                && (record.containsKey("uuid") || record.containsKey("parentUuid") || record.containsKey("message"));
    }

    private static String normalizeRole(String role) {
        if (!StringUtils.hasText(role)) {
            return null;
        }

        String normalized = role.trim().toLowerCase();
        if ("user".equals(normalized) || "assistant".equals(normalized) || "system".equals(normalized)) {
            return normalized;
        }
        return null;
    }

    private static List<String> extractTextParts(Object content) {
        List<String> texts = new ArrayList<>();
        if (content == null) {
            return texts;
        }

        if (content instanceof String text) {
            texts.add(text);
            return texts;
        }

        if (content instanceof JSONArray array) {
            for (Object item : array) {
                texts.addAll(extractTextPartsFromArrayItem(item));
            }
            return texts;
        }

        if (content instanceof JSONObject jsonObject && "text".equals(jsonObject.getString("type"))) {
            texts.add(jsonObject.getString("text"));
        }

        return texts;
    }

    private static List<String> extractTextPartsFromArrayItem(Object item) {
        List<String> texts = new ArrayList<>();
        if (item == null) {
            return texts;
        }

        if (item instanceof String text) {
            texts.add(text);
            return texts;
        }

        if (item instanceof JSONObject jsonObject && "text".equals(jsonObject.getString("type"))) {
            texts.add(jsonObject.getString("text"));
        }
        return texts;
    }
}
