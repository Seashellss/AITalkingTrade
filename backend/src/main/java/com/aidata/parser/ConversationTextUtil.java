package com.aidata.parser;

import org.springframework.util.StringUtils;

import java.util.List;

public final class ConversationTextUtil {

    private ConversationTextUtil() {
    }

    public static String normalize(String content) {
        if (content == null) {
            return "";
        }
        return content.replace("\u0000", "")
                .replace("\r\n", "\n")
                .replace("\r", "\n")
                .trim();
    }

    public static String normalizeOcr(String content) {
        String normalized = normalize(content);
        return normalized.replaceAll("\n{3,}", "\n\n");
    }

    public static String toCanonicalTranscript(List<ConversationTurn> turns) {
        if (turns == null || turns.isEmpty()) {
            return "";
        }

        StringBuilder builder = new StringBuilder();
        for (ConversationTurn turn : turns) {
            String content = normalize(turn.content());
            if (!StringUtils.hasText(content)) {
                continue;
            }

            if (builder.length() > 0) {
                builder.append("\n\n");
            }
            builder.append(turn.role()).append(":\n").append(content);
        }
        return builder.toString();
    }
}
