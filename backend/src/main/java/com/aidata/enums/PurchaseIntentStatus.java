package com.aidata.enums;

public enum PurchaseIntentStatus {
    PENDING(0, "Pending"),
    CONTACTED(1, "Contacted"),
    CLOSED(2, "Closed"),
    WON(3, "Won");

    private final Integer code;
    private final String desc;

    PurchaseIntentStatus(Integer code, String desc) {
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
