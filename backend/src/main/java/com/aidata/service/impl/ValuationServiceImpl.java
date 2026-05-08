package com.aidata.service.impl;

import com.aidata.dto.ValuationConfirmDTO;
import com.aidata.entity.Conversation;
import com.aidata.entity.ValuationResult;
import com.aidata.enums.ConversationStatus;
import com.aidata.enums.ValuationStatus;
import com.aidata.mapper.ConversationMapper;
import com.aidata.mapper.ValuationResultMapper;
import com.aidata.service.ValuationService;
import com.aidata.util.AiValuationUtil;
import com.aidata.vo.ValuationResultVO;
import com.alibaba.fastjson2.JSON;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.Map;

@Service
public class ValuationServiceImpl implements ValuationService {

    @Autowired
    private ValuationResultMapper valuationResultMapper;

    @Autowired
    private ConversationMapper conversationMapper;

    @Autowired
    private AiValuationUtil aiValuationUtil;

    @Override
    @Transactional
    public ValuationResultVO createValuation(Long userId, Long conversationId) {
        Conversation conversation = conversationMapper.selectById(conversationId);
        if (conversation == null || !conversation.getUserId().equals(userId)) {
            throw new RuntimeException("对话不存在");
        }

        ValuationResult existing = valuationResultMapper.selectByConversationId(conversationId);
        if (existing != null) {
            if (ConversationStatus.PENDING_VALUATION.getCode().equals(conversation.getStatus())) {
                conversation.setStatus(ConversationStatus.VALUATED.getCode());
                conversationMapper.updateById(conversation);
            }
            return convertToVO(existing);
        }

        Map<String, Object> aiResult = aiValuationUtil.evaluate(conversation.getOriginalContent());

        ValuationResult result = new ValuationResult();
        result.setConversationId(conversationId);
        result.setUserId(userId);
        result.setInfoDensityScore((Integer) aiResult.get("infoDensityScore"));
        result.setLogicScore((Integer) aiResult.get("logicScore"));
        result.setProfessionalScore((Integer) aiResult.get("professionalScore"));
        result.setInnovationScore((Integer) aiResult.get("innovationScore"));
        result.setCompletenessScore((Integer) aiResult.get("completenessScore"));
        result.setTotalScore((Integer) aiResult.get("totalScore"));
        result.setEstimatedPrice(BigDecimal.valueOf((Double) aiResult.get("estimatedPrice")));
        result.setValuationDetail(JSON.toJSONString(aiResult));
        result.setStatus(ValuationStatus.PENDING.getCode());
        valuationResultMapper.insert(result);

        conversation.setStatus(ConversationStatus.VALUATED.getCode());
        conversationMapper.updateById(conversation);

        return convertToVO(result);
    }

    @Override
    public ValuationResultVO getValuationResult(Long conversationId) {
        ValuationResult result = valuationResultMapper.selectByConversationId(conversationId);
        return convertToVO(result);
    }

    @Override
    @Transactional
    public void confirmValuation(Long userId, ValuationConfirmDTO dto) {
        ValuationResult result = valuationResultMapper.selectByConversationId(dto.getConversationId());
        if (result == null || !result.getUserId().equals(userId)) {
            throw new RuntimeException("估值记录不存在");
        }

        Conversation conversation = conversationMapper.selectById(dto.getConversationId());
        if (conversation == null || !conversation.getUserId().equals(userId)) {
            throw new RuntimeException("对话不存在");
        }

        if (Boolean.TRUE.equals(dto.getAccepted())) {
            result.setStatus(ValuationStatus.ACCEPTED.getCode());
            conversation.setStatus(ConversationStatus.ON_SALE.getCode());
            conversation.setIsDesensitized(1);
        } else {
            result.setStatus(ValuationStatus.REJECTED.getCode());
            conversation.setStatus(ConversationStatus.VALUATED.getCode());
        }

        valuationResultMapper.updateById(result);
        conversationMapper.updateById(conversation);
    }

    private ValuationResultVO convertToVO(ValuationResult result) {
        if (result == null) {
            return null;
        }

        ValuationResultVO vo = new ValuationResultVO();
        BeanUtils.copyProperties(result, vo);

        ValuationStatus status = ValuationStatus.PENDING;
        for (ValuationStatus valuationStatus : ValuationStatus.values()) {
            if (valuationStatus.getCode().equals(result.getStatus())) {
                status = valuationStatus;
                break;
            }
        }
        vo.setStatusDesc(status.getDesc());

        if (StringUtils.hasText(result.getValuationDetail())) {
            Map<String, Object> detail = JSON.parseObject(result.getValuationDetail(), Map.class);
            vo.setEvaluationSummary((String) detail.get("evaluationSummary"));
        }

        return vo;
    }
}
