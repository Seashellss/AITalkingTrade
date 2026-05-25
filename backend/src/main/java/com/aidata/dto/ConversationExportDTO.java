package com.aidata.dto;

import lombok.Data;

import java.util.List;

@Data
public class ConversationExportDTO {
    private List<Long> conversationIds;
    private Boolean authorizeForSale;
}
