package com.aidata.enums;

public enum ValuationStatus {
    PENDING(0, "待确认"),
    ACCEPTED(1, "用户接受"),
    REJECTED(2, "用户拒绝");

    private final Integer code;
    private final String desc;

    ValuationStatus(Integer code, String desc) {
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
