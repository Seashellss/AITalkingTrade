package com.aidata.enums;

public enum ConversationStatus {
    PENDING_VALUATION(0, "待估值"),
    VALUATED(1, "已估值"),
    ON_SALE(2, "已上架"),
    SOLD(3, "已售出"),
    OFF_SALE(4, "已下架");

    private final Integer code;
    private final String desc;

    ConversationStatus(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public Integer getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }
}
