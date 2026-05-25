package com.aidata.controller;

import com.aidata.vo.ResultVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class SystemController {

    @GetMapping("/")
    public ResultVO<Map<String, Object>> index() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("name", "AI Data Trade Backend");
        data.put("status", "running");
        data.put("docs", "/api/user/test-login, /api/conversation/market, /health");
        return ResultVO.success(data);
    }

    @GetMapping("/health")
    public ResultVO<Map<String, Object>> health() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", "UP");
        data.put("service", "ai-data-trade-backend");
        return ResultVO.success(data);
    }
}
