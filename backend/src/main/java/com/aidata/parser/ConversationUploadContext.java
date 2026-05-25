package com.aidata.parser;

import com.aidata.enums.UploadType;
import org.springframework.util.StringUtils;

public record ConversationUploadContext(String aiPlatform, UploadType uploadType, String content) {

    public ConversationUploadContext {
        aiPlatform = StringUtils.hasText(aiPlatform) ? aiPlatform.trim() : "Unknown";
        uploadType = uploadType == null ? UploadType.TEXT : uploadType;
        content = content == null ? "" : content;
    }
}
