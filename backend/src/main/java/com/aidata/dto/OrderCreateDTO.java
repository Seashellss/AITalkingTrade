package com.aidata.dto;

import lombok.Data;

import java.util.List;

@Data
public class OrderCreateDTO {
    private List<Long> listingIds;
}
