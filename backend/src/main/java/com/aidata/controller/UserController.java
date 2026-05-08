package com.aidata.controller;

import com.aidata.dto.WxLoginDTO;
import com.aidata.entity.User;
import com.aidata.service.UserService;
import com.aidata.vo.ResultVO;
import com.aidata.vo.UserVO;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/user")
public class UserController {

    @Autowired
    private UserService userService;

    @PostMapping("/wx-login")
    public ResultVO<Map<String, Object>> wxLogin(@RequestBody WxLoginDTO dto) {
        return ResultVO.success(userService.wxLogin(dto));
    }

    @PostMapping("/test-login")
    public ResultVO<Map<String, Object>> testLogin() {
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
