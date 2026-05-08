package com.aidata.service;

import com.aidata.dto.WxLoginDTO;
import com.aidata.entity.User;
import com.aidata.vo.UserVO;

import java.util.Map;

public interface UserService {

    Map<String, Object> wxLogin(WxLoginDTO dto);

    Map<String, Object> testLogin();

    UserVO getUserInfo(Long userId);

    void updateUserInfo(Long userId, User user);
}
