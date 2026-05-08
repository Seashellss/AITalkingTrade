package com.aidata.controller;

import com.aidata.dto.ConversationUploadDTO;
import com.aidata.service.ConversationService;
import com.aidata.vo.ConversationVO;
import com.aidata.vo.ResultVO;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/conversation")
public class ConversationController {

    @Autowired
    private ConversationService conversationService;

    @PostMapping("/upload")
    public ResultVO<ConversationVO> upload(HttpServletRequest request, @RequestBody ConversationUploadDTO dto) {
        Long userId = (Long) request.getAttribute("userId");
        return ResultVO.success(conversationService.uploadConversation(userId, dto));
    }

    @GetMapping("/market")
    public ResultVO<List<ConversationVO>> marketList() {
        return ResultVO.success(conversationService.getMarketList());
    }

    @GetMapping("/market/{id}")
    public ResultVO<ConversationVO> marketDetail(@PathVariable("id") Long id) {
        return ResultVO.success(conversationService.getMarketDetail(id));
    }

    @GetMapping("/list")
    public ResultVO<List<ConversationVO>> list(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        return ResultVO.success(conversationService.getConversationList(userId));
    }

    @GetMapping("/{id}")
    public ResultVO<ConversationVO> detail(HttpServletRequest request, @PathVariable("id") Long id) {
        Long userId = (Long) request.getAttribute("userId");
        return ResultVO.success(conversationService.getConversationDetail(userId, id));
    }
}
