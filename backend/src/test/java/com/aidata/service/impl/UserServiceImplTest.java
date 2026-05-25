package com.aidata.service.impl;

import com.aidata.dto.AccountLoginDTO;
import com.aidata.dto.AccountRegisterDTO;
import com.aidata.entity.User;
import com.aidata.exception.BusinessException;
import com.aidata.mapper.UserMapper;
import com.aidata.util.JwtUtil;
import com.aidata.util.PasswordUtil;
import com.aidata.util.WxApiUtil;
import com.aidata.vo.AuthResultVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock
    private UserMapper userMapper;

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private WxApiUtil wxApiUtil;

    @InjectMocks
    private UserServiceImpl userService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(userService, "mockMode", false);
        lenient().when(jwtUtil.generateToken(any())).thenReturn("stub-token");
    }

    @Test
    void registerShouldPersistUserAndReturnToken() {
        AccountRegisterDTO dto = new AccountRegisterDTO();
        dto.setAccount("Demarco");
        dto.setPassword("super-secret-1");
        dto.setConfirmPassword("super-secret-1");
        dto.setNickname("Demarco");

        when(userMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);
        doAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(1L);
            return 1;
        }).when(userMapper).insert(any(User.class));

        AuthResultVO result = userService.register(dto);

        assertThat(result.getToken()).isEqualTo("stub-token");
        assertThat(result.getUser().getAccount()).isEqualTo("demarco");
        assertThat(result.getUser().getNickname()).isEqualTo("Demarco");
        verify(userMapper).insert(any(User.class));
    }

    @Test
    void registerShouldRejectMismatchedConfirmation() {
        AccountRegisterDTO dto = new AccountRegisterDTO();
        dto.setAccount("demarco");
        dto.setPassword("super-secret-1");
        dto.setConfirmPassword("super-secret-2");

        assertThatThrownBy(() -> userService.register(dto))
                .isInstanceOf(BusinessException.class)
                .hasMessage("两次输入的密码不一致");

        verify(userMapper, never()).insert(any(User.class));
    }

    @Test
    void registerShouldRejectInvalidAccountFormat() {
        AccountRegisterDTO dto = new AccountRegisterDTO();
        dto.setAccount("9starts-with-digit");
        dto.setPassword("super-secret-1");
        dto.setConfirmPassword("super-secret-1");

        assertThatThrownBy(() -> userService.register(dto))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("账号需以字母开头");
    }

    @Test
    void registerShouldRejectShortPassword() {
        AccountRegisterDTO dto = new AccountRegisterDTO();
        dto.setAccount("demarco");
        dto.setPassword("short");
        dto.setConfirmPassword("short");

        assertThatThrownBy(() -> userService.register(dto))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("密码长度");
    }

    @Test
    void registerShouldRejectDuplicateAccount() {
        AccountRegisterDTO dto = new AccountRegisterDTO();
        dto.setAccount("demarco");
        dto.setPassword("super-secret-1");
        dto.setConfirmPassword("super-secret-1");

        User existing = new User();
        existing.setId(1L);
        existing.setAccount("demarco");
        when(userMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(existing);

        assertThatThrownBy(() -> userService.register(dto))
                .isInstanceOf(BusinessException.class)
                .hasMessage("账号已存在");
        verify(userMapper, never()).insert(any(User.class));
    }

    @Test
    void loginShouldSucceedWhenCredentialsMatch() {
        User existing = stubActiveUser("demarco", "real-password-1");

        when(userMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(existing);

        AccountLoginDTO dto = new AccountLoginDTO();
        dto.setAccount("Demarco");
        dto.setPassword("real-password-1");

        AuthResultVO result = userService.login(dto);
        assertThat(result.getToken()).isEqualTo("stub-token");
        assertThat(result.getUser().getId()).isEqualTo(7L);
        verify(userMapper).updateById(existing);
    }

    @Test
    void loginShouldRejectWrongPassword() {
        User existing = stubActiveUser("demarco", "real-password-1");
        when(userMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(existing);

        AccountLoginDTO dto = new AccountLoginDTO();
        dto.setAccount("demarco");
        dto.setPassword("wrong-password");

        assertThatThrownBy(() -> userService.login(dto))
                .isInstanceOf(BusinessException.class)
                .hasMessage("账号或密码错误");
    }

    @Test
    void loginShouldRejectDisabledAccount() {
        User existing = stubActiveUser("demarco", "real-password-1");
        existing.setStatus(0);
        when(userMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(existing);

        AccountLoginDTO dto = new AccountLoginDTO();
        dto.setAccount("demarco");
        dto.setPassword("real-password-1");

        assertThatThrownBy(() -> userService.login(dto))
                .isInstanceOf(BusinessException.class)
                .hasMessage("账号已被禁用");
    }

    @Test
    void getUserInfoShouldThrowWhenMissing() {
        when(userMapper.selectById(99L)).thenReturn(null);

        assertThatThrownBy(() -> userService.getUserInfo(99L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("用户不存在");
    }

    private User stubActiveUser(String account, String rawPassword) {
        User user = new User();
        user.setId(7L);
        user.setAccount(account);
        user.setPasswordHash(PasswordUtil.hashPassword(rawPassword));
        user.setStatus(1);
        user.setWalletBalance(BigDecimal.ZERO);
        user.setTotalIncome(BigDecimal.ZERO);
        user.setTotalUploads(0);
        user.setTotalSales(0);
        return user;
    }
}
