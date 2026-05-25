package com.aidata.service.impl;

import com.aidata.dto.AccountLoginDTO;
import com.aidata.dto.AccountRegisterDTO;
import com.aidata.dto.WxLoginDTO;
import com.aidata.entity.User;
import com.aidata.exception.BusinessException;
import com.aidata.mapper.UserMapper;
import com.aidata.service.UserService;
import com.aidata.util.JwtUtil;
import com.aidata.util.PasswordUtil;
import com.aidata.util.WxApiUtil;
import com.aidata.vo.AuthResultVO;
import com.aidata.vo.UserVO;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Slf4j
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
    public AuthResultVO register(AccountRegisterDTO dto) {
        String account = normalizeAccount(dto == null ? null : dto.getAccount());
        String password = dto == null ? null : dto.getPassword();
        String confirmPassword = dto == null ? null : dto.getConfirmPassword();

        validateAccount(account);
        validatePassword(password);
        if (!password.equals(confirmPassword)) {
            throw new BusinessException("两次输入的密码不一致");
        }

        if (findByAccount(account) != null) {
            log.warn("Registration rejected because account already exists. account={}", account);
            throw new BusinessException("账号已存在");
        }

        User user = new User();
        user.setOpenid(generateSyntheticOpenid());
        user.setAccount(account);
        user.setPasswordHash(PasswordUtil.hashPassword(password));
        user.setNickname(resolveNickname(dto == null ? null : dto.getNickname(), account));
        user.setWalletBalance(BigDecimal.ZERO);
        user.setTotalIncome(BigDecimal.ZERO);
        user.setTotalUploads(0);
        user.setTotalSales(0);
        user.setStatus(1);
        user.setLastLoginAt(LocalDateTime.now());
        userMapper.insert(user);

        log.info("User registered successfully. userId={}, account={}", user.getId(), user.getAccount());
        return buildAuthResult(user);
    }

    @Override
    @Transactional
    public AuthResultVO login(AccountLoginDTO dto) {
        String account = normalizeAccount(dto == null ? null : dto.getAccount());
        String password = dto == null ? null : dto.getPassword();

        validateAccount(account);
        if (!StringUtils.hasText(password)) {
            throw new BusinessException("请输入密码");
        }

        User user = findByAccount(account);
        if (user == null
                || !StringUtils.hasText(user.getPasswordHash())
                || !PasswordUtil.matches(password, user.getPasswordHash())) {
            log.warn("Login failed due to invalid credentials. account={}", account);
            throw new BusinessException("账号或密码错误");
        }
        if (!Integer.valueOf(1).equals(user.getStatus())) {
            log.warn("Login rejected because account is disabled. userId={}, account={}", user.getId(), account);
            throw new BusinessException("账号已被禁用");
        }

        user.setLastLoginAt(LocalDateTime.now());
        userMapper.updateById(user);

        log.info("User logged in successfully. userId={}, account={}", user.getId(), user.getAccount());
        return buildAuthResult(user);
    }

    @Override
    @Transactional
    public AuthResultVO wxLogin(WxLoginDTO dto) {
        if (dto == null || !StringUtils.hasText(dto.getCode())) {
            throw new BusinessException("微信登录凭证不能为空");
        }

        String openid;
        if (Boolean.TRUE.equals(mockMode)) {
            openid = "mock_openid_" + System.currentTimeMillis();
        } else {
            try {
                JSONObject session = wxApiUtil.code2Session(dto.getCode());
                if (session.containsKey("errcode")) {
                    throw new BusinessException("微信登录失败: " + session.getString("errmsg"));
                }
                openid = session.getString("openid");
            } catch (java.io.IOException e) {
                throw new BusinessException("微信接口请求异常: " + e.getMessage(), e);
            }
        }

        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getOpenid, openid);
        User user = userMapper.selectOne(wrapper);

        if (user == null) {
            user = new User();
            user.setOpenid(openid);
            user.setNickname(resolveNickname(dto.getNickname(), "微信用户"));
            user.setAvatarUrl(dto.getAvatarUrl());
            user.setWalletBalance(BigDecimal.ZERO);
            user.setTotalIncome(BigDecimal.ZERO);
            user.setTotalUploads(0);
            user.setTotalSales(0);
            user.setStatus(1);
            user.setLastLoginAt(LocalDateTime.now());
            userMapper.insert(user);
        } else {
            user.setLastLoginAt(LocalDateTime.now());
            if (StringUtils.hasText(dto.getNickname())) {
                user.setNickname(dto.getNickname().trim());
            }
            if (StringUtils.hasText(dto.getAvatarUrl())) {
                user.setAvatarUrl(dto.getAvatarUrl());
            }
            userMapper.updateById(user);
        }

        log.info("WeChat login succeeded. userId={}", user.getId());
        return buildAuthResult(user);
    }

    @Override
    @Transactional
    public AuthResultVO testLogin() {
        User user = new User();
        user.setOpenid("test_openid_" + System.currentTimeMillis());
        user.setAccount("demo_" + UUID.randomUUID().toString().substring(0, 8));
        user.setPasswordHash(PasswordUtil.hashPassword("demo123456"));
        user.setNickname("测试用户");
        user.setWalletBalance(new BigDecimal("100.00"));
        user.setTotalIncome(new BigDecimal("50.00"));
        user.setTotalUploads(3);
        user.setTotalSales(1);
        user.setStatus(1);
        user.setLastLoginAt(LocalDateTime.now());
        userMapper.insert(user);

        log.info("Test login user created. userId={}, account={}", user.getId(), user.getAccount());
        return buildAuthResult(user);
    }

    @Override
    public UserVO getUserInfo(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        return convertToVO(user);
    }

    @Override
    public void updateUserInfo(Long userId, User user) {
        User exist = userMapper.selectById(userId);
        if (exist == null) {
            throw new BusinessException("用户不存在");
        }
        exist.setNickname(user.getNickname());
        exist.setAvatarUrl(user.getAvatarUrl());
        exist.setPhone(user.getPhone());
        userMapper.updateById(exist);
        log.info("User profile updated. userId={}", userId);
    }

    private AuthResultVO buildAuthResult(User user) {
        String token = jwtUtil.generateToken(user.getId());
        return new AuthResultVO(token, convertToVO(user));
    }

    private UserVO convertToVO(User user) {
        UserVO vo = new UserVO();
        BeanUtils.copyProperties(user, vo);
        return vo;
    }

    private User findByAccount(String account) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getAccount, account);
        return userMapper.selectOne(wrapper);
    }

    private void validateAccount(String account) {
        if (!StringUtils.hasText(account)) {
            throw new BusinessException("请输入账号");
        }
        if (!account.matches("^[a-zA-Z][a-zA-Z0-9_]{3,31}$")) {
            throw new BusinessException("账号需以字母开头，长度 4-32 位，可包含数字和下划线");
        }
    }

    private void validatePassword(String password) {
        if (!StringUtils.hasText(password)) {
            throw new BusinessException("请输入密码");
        }
        if (password.length() < 8 || password.length() > 64) {
            throw new BusinessException("密码长度需在 8 到 64 位之间");
        }
    }

    private String normalizeAccount(String account) {
        return account == null ? null : account.trim().toLowerCase();
    }

    private String resolveNickname(String nickname, String fallback) {
        return StringUtils.hasText(nickname) ? nickname.trim() : fallback;
    }

    private String generateSyntheticOpenid() {
        return "web_" + UUID.randomUUID().toString().replace("-", "");
    }
}
