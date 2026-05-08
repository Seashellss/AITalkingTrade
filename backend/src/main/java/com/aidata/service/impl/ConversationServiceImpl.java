package com.aidata.service.impl;

import com.aidata.dto.ConversationUploadDTO;
import com.aidata.entity.Conversation;
import com.aidata.entity.ConversationRound;
import com.aidata.entity.ValuationResult;
import com.aidata.enums.ConversationStatus;
import com.aidata.enums.UploadType;
import com.aidata.enums.ValuationStatus;
import com.aidata.mapper.ConversationMapper;
import com.aidata.mapper.ConversationRoundMapper;
import com.aidata.mapper.UserMapper;
import com.aidata.mapper.ValuationResultMapper;
import com.aidata.service.ConversationService;
import com.aidata.util.DesensitizationUtil;
import com.aidata.vo.ConversationVO;
import com.aidata.vo.ValuationResultVO;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ConversationServiceImpl implements ConversationService {

    @Autowired
    private ConversationMapper conversationMapper;

    @Autowired
    private ConversationRoundMapper conversationRoundMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private ValuationResultMapper valuationResultMapper;

    @Override
    @Transactional
    public ConversationVO uploadConversation(Long userId, ConversationUploadDTO dto) {
        String content = dto.getContent();
        String title = StringUtils.hasText(dto.getTitle()) ? dto.getTitle() : generateTitle(content);

        Conversation conversation = new Conversation();
        conversation.setUserId(userId);
        conversation.setTitle(title);
        conversation.setAiPlatform(dto.getAiPlatform());
        conversation.setUploadType(dto.getUploadType() != null ? dto.getUploadType() : UploadType.TEXT.getCode());
        conversation.setOriginalContent(content);
        conversation.setDesensitizedContent(DesensitizationUtil.desensitize(content));
        conversation.setStatus(ConversationStatus.PENDING_VALUATION.getCode());
        conversation.setIsDesensitized(0);
        conversationMapper.insert(conversation);

        List<ConversationRound> rounds = parseRounds(conversation.getId(), content);
        for (ConversationRound round : rounds) {
            conversationRoundMapper.insert(round);
        }

        com.aidata.entity.User user = userMapper.selectById(userId);
        if (user != null) {
            user.setTotalUploads(user.getTotalUploads() + 1);
            userMapper.updateById(user);
        }

        return convertToDetailVO(conversation, rounds, null, true);
    }

    @Override
    public List<ConversationVO> getConversationList(Long userId) {
        LambdaQueryWrapper<Conversation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Conversation::getUserId, userId)
                .orderByDesc(Conversation::getCreatedAt);
        List<Conversation> conversations = conversationMapper.selectList(wrapper);
        Map<Long, ValuationResultVO> valuationMap = buildValuationMap(conversations);

        return conversations.stream()
                .map(conversation -> convertToSummaryVO(conversation, valuationMap.get(conversation.getId()), false))
                .collect(Collectors.toList());
    }

    @Override
    public ConversationVO getConversationDetail(Long userId, Long conversationId) {
        Conversation conversation = conversationMapper.selectById(conversationId);
        if (conversation == null || !conversation.getUserId().equals(userId)) {
            throw new RuntimeException("对话不存在");
        }

        List<ConversationRound> rounds = conversationRoundMapper.selectByConversationId(conversationId);
        ValuationResult valuationResult = valuationResultMapper.selectByConversationId(conversationId);
        return convertToDetailVO(conversation, rounds, convertValuationToVO(valuationResult), true);
    }

    @Override
    public List<ConversationVO> getMarketList() {
        LambdaQueryWrapper<Conversation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Conversation::getStatus, ConversationStatus.ON_SALE.getCode())
                .orderByDesc(Conversation::getCreatedAt);
        List<Conversation> conversations = conversationMapper.selectList(wrapper);
        Map<Long, ValuationResultVO> valuationMap = buildValuationMap(conversations);

        return conversations.stream()
                .map(conversation -> convertToSummaryVO(conversation, valuationMap.get(conversation.getId()), true))
                .collect(Collectors.toList());
    }

    @Override
    public ConversationVO getMarketDetail(Long conversationId) {
        Conversation conversation = conversationMapper.selectById(conversationId);
        if (conversation == null || !ConversationStatus.ON_SALE.getCode().equals(conversation.getStatus())) {
            throw new RuntimeException("对话不存在");
        }

        ValuationResult valuationResult = valuationResultMapper.selectByConversationId(conversationId);
        return convertToDetailVO(conversation, Collections.emptyList(), convertValuationToVO(valuationResult), false);
    }

    private List<ConversationRound> parseRounds(Long conversationId, String content) {
        List<ConversationRound> rounds = new ArrayList<>();
        if (!StringUtils.hasText(content)) {
            return rounds;
        }

        String[] lines = content.split("\\r?\\n");
        int roundNo = 1;
        StringBuilder currentContent = new StringBuilder();
        String currentRole = null;

        for (String rawLine : lines) {
            String line = rawLine.trim();
            if (line.isEmpty()) {
                continue;
            }

            String detectedRole = detectRole(line);
            if (detectedRole != null) {
                if (currentRole != null && !currentContent.isEmpty()) {
                    rounds.add(buildRound(conversationId, roundNo++, currentRole, currentContent.toString().trim()));
                }
                currentRole = detectedRole;
                currentContent = new StringBuilder(extractContent(line));
            } else if (currentRole != null) {
                currentContent.append("\n").append(line);
            }
        }

        if (currentRole != null && !currentContent.isEmpty()) {
            rounds.add(buildRound(conversationId, roundNo, currentRole, currentContent.toString().trim()));
        }

        return rounds;
    }

    private ConversationRound buildRound(Long conversationId, int roundNo, String role, String content) {
        ConversationRound round = new ConversationRound();
        round.setConversationId(conversationId);
        round.setRoundNo(roundNo);
        round.setRole(role);
        round.setContent(content);
        return round;
    }

    private String detectRole(String line) {
        String lowerLine = line.toLowerCase();
        if (startsWithAny(lowerLine, "用户:", "用户：", "user:", "user：", "q:", "q：", "question:", "question：", "我:", "我：", "human:", "human：")) {
            return "user";
        }
        if (startsWithAny(lowerLine, "ai:", "ai：", "assistant:", "assistant：", "a:", "a：", "answer:", "answer：", "bot:", "bot：")) {
            return "assistant";
        }
        return null;
    }

    private boolean startsWithAny(String text, String... prefixes) {
        for (String prefix : prefixes) {
            if (text.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    private String extractContent(String line) {
        int englishColonIdx = line.indexOf(':');
        int chineseColonIdx = line.indexOf('：');
        int idx;
        if (englishColonIdx < 0) {
            idx = chineseColonIdx;
        } else if (chineseColonIdx < 0) {
            idx = englishColonIdx;
        } else {
            idx = Math.min(englishColonIdx, chineseColonIdx);
        }

        if (idx > -1 && idx < line.length() - 1) {
            return line.substring(idx + 1).trim();
        }
        return line.trim();
    }

    private String generateTitle(String content) {
        if (!StringUtils.hasText(content)) {
            return "未命名对话";
        }
        String firstLine = content.split("\\r?\\n")[0].trim();
        if (firstLine.length() > 20) {
            firstLine = firstLine.substring(0, 20) + "...";
        }
        return firstLine;
    }

    private Map<Long, ValuationResultVO> buildValuationMap(List<Conversation> conversations) {
        if (conversations == null || conversations.isEmpty()) {
            return Collections.emptyMap();
        }

        List<Long> conversationIds = conversations.stream()
                .map(Conversation::getId)
                .collect(Collectors.toList());

        return valuationResultMapper.selectByConversationIds(conversationIds).stream()
                .map(this::convertValuationToVO)
                .filter(valuation -> valuation != null && valuation.getConversationId() != null)
                .collect(Collectors.toMap(
                        ValuationResultVO::getConversationId,
                        valuation -> valuation,
                        (left, right) -> left,
                        LinkedHashMap::new
                ));
    }

    private ConversationVO convertToSummaryVO(Conversation conversation, ValuationResultVO valuation, boolean marketMode) {
        ConversationVO vo = createBaseVO(conversation, valuation);
        Integer roundCount = conversationRoundMapper.countByConversationId(conversation.getId());
        vo.setRoundCount(roundCount != null ? roundCount : 0);

        String previewSource = marketMode ? conversation.getDesensitizedContent() : conversation.getOriginalContent();
        vo.setContentPreview(buildPreview(previewSource, 100));
        return vo;
    }

    private ConversationVO convertToDetailVO(Conversation conversation, List<ConversationRound> rounds, ValuationResultVO valuation, boolean includeOriginalContent) {
        ConversationVO vo = createBaseVO(conversation, valuation);
        List<ConversationRound> safeRounds = rounds == null ? Collections.emptyList() : rounds;

        vo.setRoundCount(!safeRounds.isEmpty() ? safeRounds.size() : getRoundCount(conversation.getId()));
        vo.setContentPreview(buildPreview(includeOriginalContent ? conversation.getOriginalContent() : conversation.getDesensitizedContent(), 140));
        vo.setDesensitizedContent(conversation.getDesensitizedContent());

        if (includeOriginalContent) {
            vo.setOriginalContent(conversation.getOriginalContent());
        }

        if (!safeRounds.isEmpty()) {
            vo.setRounds(safeRounds.stream().map(round -> {
                ConversationVO.RoundVO roundVO = new ConversationVO.RoundVO();
                roundVO.setRoundNo(round.getRoundNo());
                roundVO.setRole(round.getRole());
                roundVO.setContent(round.getContent());
                return roundVO;
            }).collect(Collectors.toList()));
        }

        return vo;
    }

    private ConversationVO createBaseVO(Conversation conversation, ValuationResultVO valuation) {
        ConversationVO vo = new ConversationVO();
        BeanUtils.copyProperties(conversation, vo);

        UploadType uploadType = UploadType.TEXT;
        for (UploadType type : UploadType.values()) {
            if (type.getCode().equals(conversation.getUploadType())) {
                uploadType = type;
                break;
            }
        }
        vo.setUploadTypeDesc(uploadType.getDesc());

        ConversationStatus status = ConversationStatus.PENDING_VALUATION;
        for (ConversationStatus conversationStatus : ConversationStatus.values()) {
            if (conversationStatus.getCode().equals(conversation.getStatus())) {
                status = conversationStatus;
                break;
            }
        }
        vo.setStatusDesc(status.getDesc());
        vo.setValuation(valuation);
        return vo;
    }

    private Integer getRoundCount(Long conversationId) {
        Integer count = conversationRoundMapper.countByConversationId(conversationId);
        return count != null ? count : 0;
    }

    private ValuationResultVO convertValuationToVO(ValuationResult result) {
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

    private String buildPreview(String content, int maxLength) {
        if (!StringUtils.hasText(content)) {
            return "";
        }

        String normalized = content.replace("\r", " ").replace("\n", " ").trim();
        if (normalized.length() <= maxLength) {
            return normalized;
        }
        return normalized.substring(0, maxLength) + "...";
    }
}
