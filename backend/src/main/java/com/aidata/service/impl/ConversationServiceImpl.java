package com.aidata.service.impl;

import com.aidata.dto.ConversationUploadDTO;
import com.aidata.entity.Conversation;
import com.aidata.entity.ConversationRound;
import com.aidata.enums.ConversationStatus;
import com.aidata.enums.UploadType;
import com.aidata.mapper.ConversationMapper;
import com.aidata.mapper.ConversationRoundMapper;
import com.aidata.mapper.UserMapper;
import com.aidata.service.ConversationService;
import com.aidata.util.DesensitizationUtil;
import com.aidata.vo.ConversationVO;
import com.aidata.vo.ValuationResultVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class ConversationServiceImpl implements ConversationService {

    @Autowired
    private ConversationMapper conversationMapper;

    @Autowired
    private ConversationRoundMapper conversationRoundMapper;

    @Autowired
    private UserMapper userMapper;

    private static final Pattern ROUND_PATTERN = Pattern.compile(
            "^(用户|User|Q|Question|我|Human):\\s*(.+)$|^(AI|Assistant|A|Answer|Bot):\\s*(.+)$",
            Pattern.CASE_INSENSITIVE | Pattern.MULTILINE
    );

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
        if (!rounds.isEmpty()) {
            for (ConversationRound round : rounds) {
                conversationRoundMapper.insert(round);
            }
        }

        com.aidata.entity.User user = userMapper.selectById(userId);
        if (user != null) {
            user.setTotalUploads(user.getTotalUploads() + 1);
            userMapper.updateById(user);
        }

        return convertToVO(conversation, rounds, null);
    }

    @Override
    public List<ConversationVO> getConversationList(Long userId) {
        LambdaQueryWrapper<Conversation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Conversation::getUserId, userId)
                .orderByDesc(Conversation::getCreatedAt);
        List<Conversation> list = conversationMapper.selectList(wrapper);
        return list.stream().map(c -> {
            List<ConversationRound> rounds = conversationRoundMapper.selectByConversationId(c.getId());
            return convertToVO(c, rounds, null);
        }).collect(Collectors.toList());
    }

    @Override
    public ConversationVO getConversationDetail(Long userId, Long conversationId) {
        Conversation conversation = conversationMapper.selectById(conversationId);
        if (conversation == null || !conversation.getUserId().equals(userId)) {
            throw new RuntimeException("对话不存在");
        }
        List<ConversationRound> rounds = conversationRoundMapper.selectByConversationId(conversationId);
        return convertToVO(conversation, rounds, null);
    }

    public ConversationVO getConversationDetailWithValuation(Long userId, Long conversationId, ValuationResultVO valuation) {
        Conversation conversation = conversationMapper.selectById(conversationId);
        if (conversation == null || !conversation.getUserId().equals(userId)) {
            throw new RuntimeException("对话不存在");
        }
        List<ConversationRound> rounds = conversationRoundMapper.selectByConversationId(conversationId);
        return convertToVO(conversation, rounds, valuation);
    }

    private List<ConversationRound> parseRounds(Long conversationId, String content) {
        List<ConversationRound> rounds = new ArrayList<>();
        String[] lines = content.split("\\r?\\n");
        int roundNo = 1;
        StringBuilder currentContent = new StringBuilder();
        String currentRole = null;

        for (String line : lines) {
            line = line.trim();
            if (line.isEmpty()) continue;

            String detectedRole = detectRole(line);
            if (detectedRole != null) {
                if (currentRole != null && !currentContent.isEmpty()) {
                    ConversationRound round = new ConversationRound();
                    round.setConversationId(conversationId);
                    round.setRoundNo(roundNo++);
                    round.setRole(currentRole);
                    round.setContent(currentContent.toString().trim());
                    rounds.add(round);
                }
                currentRole = detectedRole;
                currentContent = new StringBuilder(extractContent(line));
            } else if (currentRole != null) {
                currentContent.append("\\n").append(line);
            }
        }

        if (currentRole != null && !currentContent.isEmpty()) {
            ConversationRound round = new ConversationRound();
            round.setConversationId(conversationId);
            round.setRoundNo(roundNo);
            round.setRole(currentRole);
            round.setContent(currentContent.toString().trim());
            rounds.add(round);
        }

        return rounds;
    }

    private String detectRole(String line) {
        String lower = line.toLowerCase();
        if (lower.startsWith("用户:") || lower.startsWith("user:") ||
            lower.startsWith("q:") || lower.startsWith("question:") ||
            lower.startsWith("我:") || lower.startsWith("human:")) {
            return "user";
        }
        if (lower.startsWith("ai:") || lower.startsWith("assistant:") ||
            lower.startsWith("a:") || lower.startsWith("answer:") ||
            lower.startsWith("bot:")) {
            return "assistant";
        }
        return null;
    }

    private String extractContent(String line) {
        int idx = line.indexOf(':');
        if (idx > 0 && idx < line.length() - 1) {
            return line.substring(idx + 1).trim();
        }
        return line;
    }

    private String generateTitle(String content) {
        if (content == null || content.isEmpty()) {
            return "未命名对话";
        }
        String firstLine = content.split("\\r?\\n")[0].trim();
        if (firstLine.length() > 20) {
            firstLine = firstLine.substring(0, 20) + "...";
        }
        return firstLine;
    }

    private ConversationVO convertToVO(Conversation conversation, List<ConversationRound> rounds, ValuationResultVO valuation) {
        ConversationVO vo = new ConversationVO();
        BeanUtils.copyProperties(conversation, vo);

        UploadType uploadType = UploadType.values()[0];
        for (UploadType type : UploadType.values()) {
            if (type.getCode().equals(conversation.getUploadType())) {
                uploadType = type;
                break;
            }
        }
        vo.setUploadTypeDesc(uploadType.getDesc());

        ConversationStatus status = ConversationStatus.PENDING_VALUATION;
        for (ConversationStatus s : ConversationStatus.values()) {
            if (s.getCode().equals(conversation.getStatus())) {
                status = s;
                break;
            }
        }
        vo.setStatusDesc(status.getDesc());

        if (rounds != null) {
            vo.setRounds(rounds.stream().map(r -> {
                ConversationVO.RoundVO rv = new ConversationVO.RoundVO();
                rv.setRoundNo(r.getRoundNo());
                rv.setRole(r.getRole());
                rv.setContent(r.getContent());
                return rv;
            }).collect(Collectors.toList()));
        }

        vo.setValuation(valuation);
        return vo;
    }
}
