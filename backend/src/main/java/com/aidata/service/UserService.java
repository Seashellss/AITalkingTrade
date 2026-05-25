package com.aidata.service;

import com.aidata.dto.AccountLoginDTO;
import com.aidata.dto.AccountRegisterDTO;
import com.aidata.dto.WxLoginDTO;
import com.aidata.entity.User;
import com.aidata.vo.AuthResultVO;
import com.aidata.vo.UserVO;

public interface UserService {

    AuthResultVO register(AccountRegisterDTO dto);

    AuthResultVO login(AccountLoginDTO dto);

    AuthResultVO wxLogin(WxLoginDTO dto);

    AuthResultVO testLogin();

    UserVO getUserInfo(Long userId);

    void updateUserInfo(Long userId, User user);
}
