package com.aidata.dto;

import lombok.Data;

@Data
public class ConversationUploadDTO {
    private String title;
    private String aiPlatform;
    private Integer uploadType;
    private String content;
}
