package com.aidata.controller;

import com.aidata.dto.AccountLoginDTO;
import com.aidata.dto.AccountRegisterDTO;
import com.aidata.dto.WxLoginDTO;
import com.aidata.entity.User;
import com.aidata.service.UserService;
import com.aidata.vo.AuthResultVO;
import com.aidata.vo.ResultVO;
import com.aidata.vo.UserVO;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/user")
public class UserController {

    @Autowired
    private UserService userService;

    @PostMapping("/register")
    public ResultVO<AuthResultVO> register(@RequestBody AccountRegisterDTO dto) {
        return ResultVO.success(userService.register(dto));
    }

    @PostMapping("/login")
    public ResultVO<AuthResultVO> login(@RequestBody AccountLoginDTO dto) {
        return ResultVO.success(userService.login(dto));
    }

    @PostMapping("/wx-login")
    public ResultVO<AuthResultVO> wxLogin(@RequestBody WxLoginDTO dto) {
        return ResultVO.success(userService.wxLogin(dto));
    }

    @PostMapping("/test-login")
    public ResultVO<AuthResultVO> testLogin() {
        return ResultVO.success(userService.testLogin());
    }

    @GetMapping("/info")
    public ResultVO<UserVO> getUserInfo(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        return ResultVO.success(userService.getUserInfo(userId));
    }

    @PutMapping("/info")
    public ResultVO<Void> updateUserInfo(HttpServletRequest request, @RequestBody User user) {
        Long userId = (Long) request.getAttribute("userId");
        userService.updateUserInfo(userId, user);
        return ResultVO.success();
    }
}
