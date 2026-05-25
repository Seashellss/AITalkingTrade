package com.aidata.parser;

import org.springframework.util.StringUtils;

import java.util.Locale;

public record ConversationTurn(String role, String content) {

    public ConversationTurn {
        role = StringUtils.hasText(role) ? role.trim().toLowerCase(Locale.ROOT) : "user";
        content = content == null ? "" : content.trim();
    }
}
