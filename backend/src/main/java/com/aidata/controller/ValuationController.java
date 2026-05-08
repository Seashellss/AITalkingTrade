package com.aidata.controller;

import com.aidata.dto.ValuationConfirmDTO;
import com.aidata.service.ValuationService;
import com.aidata.vo.ResultVO;
import com.aidata.vo.ValuationResultVO;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/valuation")
public class ValuationController {

    @Autowired
    private ValuationService valuationService;

    @PostMapping("/create/{conversationId}")
    public ResultVO<ValuationResultVO> create(HttpServletRequest request, @PathVariable("conversationId") Long conversationId) {
        Long userId = (Long) request.getAttribute("userId");
        return ResultVO.success(valuationService.createValuation(userId, conversationId));
    }

    @GetMapping("/{conversationId}")
    public ResultVO<ValuationResultVO> getResult(@PathVariable("conversationId") Long conversationId) {
        return ResultVO.success(valuationService.getValuationResult(conversationId));
    }

    @PostMapping("/confirm")
    public ResultVO<Void> confirm(HttpServletRequest request, @RequestBody ValuationConfirmDTO dto) {
        Long userId = (Long) request.getAttribute("userId");
        valuationService.confirmValuation(userId, dto);
        return ResultVO.success();
    }
}
