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

        String content = conversation.getOriginalContent();
        Map<String, Object> aiResult = aiValuationUtil.evaluate(content);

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
        if (result == null) {
            return null;
        }
        return convertToVO(result);
    }

    @Override
    @Transactional
    public void confirmValuation(Long userId, ValuationConfirmDTO dto) {
        ValuationResult result = valuationResultMapper.selectByConversationId(dto.getConversationId());
        if (result == null || !result.getUserId().equals(userId)) {
            throw new RuntimeException("估值记录不存在");
        }

        if (dto.getAccepted()) {
            result.setStatus(ValuationStatus.ACCEPTED.getCode());
            Conversation conversation = conversationMapper.selectById(dto.getConversationId());
            conversation.setStatus(ConversationStatus.ON_SALE.getCode());
            conversation.setIsDesensitized(1);
            conversationMapper.updateById(conversation);
        } else {
            result.setStatus(ValuationStatus.REJECTED.getCode());
        }
        valuationResultMapper.updateById(result);
    }

    private ValuationResultVO convertToVO(ValuationResult result) {
        ValuationResultVO vo = new ValuationResultVO();
        BeanUtils.copyProperties(result, vo);

        ValuationStatus status = ValuationStatus.PENDING;
        for (ValuationStatus s : ValuationStatus.values()) {
            if (s.getCode().equals(result.getStatus())) {
                status = s;
                break;
            }
        }
        vo.setStatusDesc(status.getDesc());

        if (result.getValuationDetail() != null) {
            Map<String, Object> detail = JSON.parseObject(result.getValuationDetail());
            vo.setEvaluationSummary((String) detail.get("evaluationSummary"));
        }
        return vo;
    }
}
