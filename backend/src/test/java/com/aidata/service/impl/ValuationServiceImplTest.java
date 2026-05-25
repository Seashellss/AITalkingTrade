package com.aidata.service.impl;

import com.aidata.dto.ValuationConfirmDTO;
import com.aidata.entity.Conversation;
import com.aidata.entity.ValuationResult;
import com.aidata.enums.ConversationStatus;
import com.aidata.enums.ValuationStatus;
import com.aidata.exception.BusinessException;
import com.aidata.mapper.ConversationMapper;
import com.aidata.mapper.ValuationResultMapper;
import com.aidata.util.AiValuationUtil;
import com.aidata.vo.ValuationResultVO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ValuationServiceImplTest {

    @Mock
    private ValuationResultMapper valuationResultMapper;

    @Mock
    private ConversationMapper conversationMapper;

    @Mock
    private AiValuationUtil aiValuationUtil;

    @InjectMocks
    private ValuationServiceImpl valuationService;

    @Test
    void createValuationShouldRejectForeignConversation() {
        Conversation conversation = newConversation(99L, 5L);
        when(conversationMapper.selectById(99L)).thenReturn(conversation);

        assertThatThrownBy(() -> valuationService.createValuation(7L, 99L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("对话不存在");
    }

    @Test
    void createValuationShouldReuseExistingResult() {
        Conversation conversation = newConversation(99L, 7L);
        conversation.setStatus(ConversationStatus.PENDING_VALUATION.getCode());
        when(conversationMapper.selectById(99L)).thenReturn(conversation);

        ValuationResult existing = newValuationResult(99L, 7L, ValuationStatus.ACCEPTED);
        when(valuationResultMapper.selectByConversationId(99L)).thenReturn(existing);

        ValuationResultVO result = valuationService.createValuation(7L, 99L);

        assertThat(result.getId()).isEqualTo(existing.getId());
        assertThat(conversation.getStatus()).isEqualTo(ConversationStatus.VALUATED.getCode());
        verify(conversationMapper).updateById(conversation);
        verify(valuationResultMapper, never()).insert(any(ValuationResult.class));
    }

    @Test
    void createValuationShouldPersistAiResultWhenAbsent() {
        Conversation conversation = newConversation(99L, 7L);
        conversation.setStatus(ConversationStatus.PENDING_VALUATION.getCode());
        conversation.setOriginalContent("some content");
        when(conversationMapper.selectById(99L)).thenReturn(conversation);
        when(valuationResultMapper.selectByConversationId(99L)).thenReturn(null);

        Map<String, Object> aiResult = new HashMap<>();
        aiResult.put("infoDensityScore", 80);
        aiResult.put("logicScore", 75);
        aiResult.put("professionalScore", 70);
        aiResult.put("innovationScore", 65);
        aiResult.put("completenessScore", 90);
        aiResult.put("totalScore", 76);
        aiResult.put("estimatedPrice", 12.5);
        aiResult.put("evaluationSummary", "looks great");
        when(aiValuationUtil.evaluate("some content")).thenReturn(aiResult);

        ValuationResultVO result = valuationService.createValuation(7L, 99L);

        ArgumentCaptor<ValuationResult> captor = ArgumentCaptor.forClass(ValuationResult.class);
        verify(valuationResultMapper).insert(captor.capture());
        ValuationResult inserted = captor.getValue();
        assertThat(inserted.getTotalScore()).isEqualTo(76);
        assertThat(inserted.getEstimatedPrice()).isEqualByComparingTo(BigDecimal.valueOf(12.5));
        assertThat(inserted.getStatus()).isEqualTo(ValuationStatus.PENDING.getCode());

        assertThat(conversation.getStatus()).isEqualTo(ConversationStatus.VALUATED.getCode());
        verify(conversationMapper).updateById(conversation);

        assertThat(result.getTotalScore()).isEqualTo(76);
        assertThat(result.getEvaluationSummary()).isEqualTo("looks great");
    }

    @Test
    void confirmAcceptedShouldMarkValuationAcceptedAndDesensitized() {
        ValuationConfirmDTO dto = new ValuationConfirmDTO();
        dto.setConversationId(99L);
        dto.setAccepted(true);

        ValuationResult result = newValuationResult(99L, 7L, ValuationStatus.PENDING);
        when(valuationResultMapper.selectByConversationId(99L)).thenReturn(result);

        Conversation conversation = newConversation(99L, 7L);
        conversation.setStatus(ConversationStatus.PENDING_VALUATION.getCode());
        conversation.setIsDesensitized(0);
        when(conversationMapper.selectById(99L)).thenReturn(conversation);

        valuationService.confirmValuation(7L, dto);

        assertThat(result.getStatus()).isEqualTo(ValuationStatus.ACCEPTED.getCode());
        assertThat(conversation.getStatus()).isEqualTo(ConversationStatus.VALUATED.getCode());
        assertThat(conversation.getIsDesensitized()).isEqualTo(1);
        verify(valuationResultMapper).updateById(result);
        verify(conversationMapper).updateById(conversation);
    }

    @Test
    void confirmRejectedShouldMarkValuationRejectedAndKeepRawContent() {
        ValuationConfirmDTO dto = new ValuationConfirmDTO();
        dto.setConversationId(99L);
        dto.setAccepted(false);

        ValuationResult result = newValuationResult(99L, 7L, ValuationStatus.PENDING);
        when(valuationResultMapper.selectByConversationId(99L)).thenReturn(result);

        Conversation conversation = newConversation(99L, 7L);
        conversation.setStatus(ConversationStatus.PENDING_VALUATION.getCode());
        conversation.setIsDesensitized(0);
        when(conversationMapper.selectById(99L)).thenReturn(conversation);

        valuationService.confirmValuation(7L, dto);

        assertThat(result.getStatus()).isEqualTo(ValuationStatus.REJECTED.getCode());
        assertThat(conversation.getStatus()).isEqualTo(ConversationStatus.VALUATED.getCode());
        assertThat(conversation.getIsDesensitized()).isEqualTo(0);
    }

    @Test
    void confirmShouldRejectMissingValuation() {
        ValuationConfirmDTO dto = new ValuationConfirmDTO();
        dto.setConversationId(99L);
        dto.setAccepted(true);
        when(valuationResultMapper.selectByConversationId(99L)).thenReturn(null);

        assertThatThrownBy(() -> valuationService.confirmValuation(7L, dto))
                .isInstanceOf(BusinessException.class)
                .hasMessage("估值记录不存在");
    }

    @Test
    void confirmShouldRejectNullDto() {
        assertThatThrownBy(() -> valuationService.confirmValuation(7L, null))
                .isInstanceOf(BusinessException.class)
                .hasMessage("估值确认参数不能为空");
    }

    private Conversation newConversation(Long id, Long userId) {
        Conversation conversation = new Conversation();
        conversation.setId(id);
        conversation.setUserId(userId);
        return conversation;
    }

    private ValuationResult newValuationResult(Long conversationId, Long userId, ValuationStatus status) {
        ValuationResult result = new ValuationResult();
        result.setId(11L);
        result.setConversationId(conversationId);
        result.setUserId(userId);
        result.setStatus(status.getCode());
        result.setTotalScore(70);
        result.setEstimatedPrice(BigDecimal.valueOf(10));
        return result;
    }
}
