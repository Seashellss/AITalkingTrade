package com.aidata.service;

import com.aidata.dto.ConversationExportDTO;
import com.aidata.dto.ConversationUploadDTO;
import com.aidata.vo.ConversationExportResultVO;
import com.aidata.vo.ConversationVO;

import java.util.List;

public interface ConversationService {

    ConversationVO uploadConversation(Long userId, ConversationUploadDTO dto);

    List<ConversationVO> getConversationList(Long userId);

    ConversationVO getConversationDetail(Long userId, Long conversationId);

    List<ConversationVO> getMarketList();

    ConversationVO getMarketDetail(Long conversationId);

    ConversationExportResultVO exportConversationsAsJsonl(Long userId, ConversationExportDTO dto);

    List<ConversationVO> getDatasetList(String domain, String language, Double minQuality, Boolean authorized, int limit);
}
