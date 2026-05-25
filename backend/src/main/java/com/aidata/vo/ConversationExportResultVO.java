package com.aidata.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class ConversationExportResultVO {
    private String filename;
    private String content;
    private Integer conversationCount;
    private Boolean authorizeForSale;
}
