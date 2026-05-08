package com.aidata.enums;

public enum UploadType {
    TEXT(1, "文本粘贴"),
    OCR(2, "截图OCR"),
    FILE(3, "文件导入");

    private final Integer code;
    private final String desc;

    UploadType(Integer code, String desc) {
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
