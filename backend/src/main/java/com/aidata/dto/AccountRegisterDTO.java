package com.aidata.dto;

import lombok.Data;

@Data
public class AccountRegisterDTO {
    private String account;
    private String password;
    private String confirmPassword;
    private String nickname;
}
