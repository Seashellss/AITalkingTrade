package com.aidata.service.impl;

import com.aidata.dto.WxLoginDTO;
import com.aidata.entity.User;
import com.aidata.mapper.UserMapper;
import com.aidata.service.UserService;
import com.aidata.util.JwtUtil;
import com.aidata.util.WxApiUtil;
import com.aidata.vo.UserVO;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

@Service
public class UserServiceImpl implements UserService {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private WxApiUtil wxApiUtil;

    @Value("${app.mock-mode:false}")
    private Boolean mockMode;

    @Override
    @Transactional
    public Map<String, Object> wxLogin(WxLoginDTO dto) {
        String openid;
        if (Boolean.TRUE.equals(mockMode)) {
            openid = "mock_openid_" + System.currentTimeMillis();
        } else {
            try {
                JSONObject session = wxApiUtil.code2Session(dto.getCode());
                if (session.containsKey("errcode")) {
                    throw new RuntimeException("微信登录失败: " + session.getString("errmsg"));
                }
                openid = session.getString("openid");
            } catch (java.io.IOException e) {
                throw new RuntimeException("微信接口请求异常: " + e.getMessage());
            }
        }

        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getOpenid, openid);
        User user = userMapper.selectOne(wrapper);

        if (user == null) {
            user = new User();
            user.setOpenid(openid);
            user.setNickname(dto.getNickname() != null ? dto.getNickname() : "微信用户");
            user.setAvatarUrl(dto.getAvatarUrl());
            user.setWalletBalance(BigDecimal.ZERO);
            user.setTotalIncome(BigDecimal.ZERO);
            user.setTotalUploads(0);
            user.setTotalSales(0);
            user.setStatus(1);
            userMapper.insert(user);
        }

        String token = jwtUtil.generateToken(user.getId());
        Map<String, Object> result = new HashMap<>();
        result.put("token", token);
        result.put("user", convertToVO(user));
        return result;
    }

    @Override
    @Transactional
    public Map<String, Object> testLogin() {
        String openid = "test_openid_" + System.currentTimeMillis();
        User user = new User();
        user.setOpenid(openid);
        user.setNickname("测试用户");
        user.setWalletBalance(new BigDecimal("100.00"));
        user.setTotalIncome(new BigDecimal("50.00"));
        user.setTotalUploads(3);
        user.setTotalSales(1);
        user.setStatus(1);
        userMapper.insert(user);

        String token = jwtUtil.generateToken(user.getId());
        Map<String, Object> result = new HashMap<>();
        result.put("token", token);
        result.put("user", convertToVO(user));
        return result;
    }

    @Override
    public UserVO getUserInfo(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        return convertToVO(user);
    }

    @Override
    public void updateUserInfo(Long userId, User user) {
        User exist = userMapper.selectById(userId);
        if (exist == null) {
            throw new RuntimeException("用户不存在");
        }
        exist.setNickname(user.getNickname());
        exist.setAvatarUrl(user.getAvatarUrl());
        exist.setPhone(user.getPhone());
        userMapper.updateById(exist);
    }

    private UserVO convertToVO(User user) {
        UserVO vo = new UserVO();
        BeanUtils.copyProperties(user, vo);
        return vo;
    }
}
