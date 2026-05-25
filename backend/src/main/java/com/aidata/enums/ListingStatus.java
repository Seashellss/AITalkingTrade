package com.aidata.enums;

public enum ListingStatus {
    DRAFT(0, "Draft"),
    PUBLISHED(1, "Published"),
    SOLD(2, "Sold"),
    OFF_SALE(3, "Off Sale");

    private final Integer code;
    private final String desc;

    ListingStatus(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public Integer getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }

    public static ListingStatus fromCode(Integer code) {
        for (ListingStatus status : values()) {
            if (status.code.equals(code)) {
                return status;
            }
        }
        return DRAFT;
    }
}
