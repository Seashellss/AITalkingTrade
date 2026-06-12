package com.aidata.controller;

import com.aidata.dto.ConversationExportDTO;
import com.aidata.dto.ConversationUploadDTO;
import com.aidata.service.ConversationService;
import com.aidata.vo.ConversationExportResultVO;
import com.aidata.vo.ConversationVO;
import com.aidata.vo.ResultVO;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.net.URLEncoder;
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

    @PostMapping(value = "/export/jsonl", produces = "application/x-ndjson;charset=UTF-8")
    public ResponseEntity<byte[]> exportJsonl(HttpServletRequest request, @RequestBody ConversationExportDTO dto) {
        Long userId = (Long) request.getAttribute("userId");
        ConversationExportResultVO result = conversationService.exportConversationsAsJsonl(userId, dto);
        String filename = URLEncoder.encode(result.getFilename(), StandardCharsets.UTF_8).replace("+", "%20");
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + filename)
                .contentType(MediaType.parseMediaType("application/x-ndjson;charset=UTF-8"))
                .body(result.getContent().getBytes(StandardCharsets.UTF_8));
    }

    @GetMapping("/dataset")
    public ResultVO<List<ConversationVO>> dataset(
            @RequestParam(required = false) String domain,
            @RequestParam(required = false) String language,
            @RequestParam(required = false) Double minQuality,
            @RequestParam(required = false) Boolean authorized,
            @RequestParam(defaultValue = "100") int limit
    ) {
        return ResultVO.success(conversationService.getDatasetList(domain, language, minQuality, authorized, limit));
    }

    @GetMapping("/{id}")
    public ResultVO<ConversationVO> detail(HttpServletRequest request, @PathVariable("id") Long id) {
        Long userId = (Long) request.getAttribute("userId");
        return ResultVO.success(conversationService.getConversationDetail(userId, id));
    }
}
