package com.aidata.service.impl;

import com.aidata.dto.ConversationExportDTO;
import com.aidata.dto.ConversationUploadDTO;
import com.aidata.entity.Conversation;
import com.aidata.entity.ConversationRound;
import com.aidata.entity.ValuationResult;
import com.aidata.enums.ConversationStatus;
import com.aidata.enums.UploadType;
import com.aidata.enums.ValuationStatus;
import com.aidata.exception.BusinessException;
import com.aidata.mapper.ConversationMapper;
import com.aidata.mapper.ConversationRoundMapper;
import com.aidata.mapper.UserMapper;
import com.aidata.mapper.ValuationResultMapper;
import com.aidata.parser.ConversationUploadPreprocessorRegistry;
import com.aidata.service.ConversationService;
import com.aidata.util.AiValuationUtil;
import com.aidata.util.DesensitizationUtil;
import com.aidata.util.JsonlExportUtil;
import com.aidata.vo.ConversationExportResultVO;
import com.aidata.vo.ConversationVO;
import com.aidata.vo.ValuationResultVO;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;

@Slf4j
@Service
public class ConversationServiceImpl implements ConversationService {

    private static final Set<String> USER_ROLE_LABELS = Set.of(
            "user", "用户", "我", "human", "question", "q", "提问"
    );

    private static final Set<String> SYSTEM_ROLE_LABELS = Set.of(
            "system", "系统", "prompt"
    );

    private static final Set<String> ASSISTANT_ROLE_LABELS = Set.of(
            "assistant", "ai", "助手", "answer", "a", "bot"
    );

    private static final Set<String> ASSISTANT_PLATFORM_PREFIXES = Set.of(
            "chatgpt", "gpt", "claude", "deepseek", "gemini", "copilot",
            "kimi", "doubao", "tongyi", "yuanbao", "wenxin", "spark", "zhipu",
            "豆包", "通义", "元宝", "文心", "星火", "智谱", "通义千问", "文心一言"
    );

    @Autowired
    private ConversationMapper conversationMapper;

    @Autowired
    private ConversationRoundMapper conversationRoundMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private ValuationResultMapper valuationResultMapper;

    @Autowired
    private AiValuationUtil aiValuationUtil;

    @Autowired
    private ConversationUploadPreprocessorRegistry conversationUploadPreprocessorRegistry;

    @Override
    @Transactional
    public ConversationVO uploadConversation(Long userId, ConversationUploadDTO dto) {
        String content = normalizeContent(dto == null ? null : dto.getContent());
        if (!StringUtils.hasText(content)) {
            throw new BusinessException("请先输入对话内容");
        }

        String aiPlatform = resolveAiPlatform(dto);
        UploadType uploadType = resolveUploadType(dto);
        content = conversationUploadPreprocessorRegistry.preprocess(aiPlatform, uploadType, content);
        List<ParsedRoundDraft> parsedRoundDrafts = parseRoundDrafts(content, aiPlatform);
        String title = dto != null && StringUtils.hasText(dto.getTitle())
                ? dto.getTitle().trim()
                : generateTitle(content, parsedRoundDrafts);

        Conversation conversation = new Conversation();
        conversation.setUserId(userId);
        conversation.setTitle(title);
        conversation.setAiPlatform(aiPlatform);
        conversation.setUploadType(uploadType.getCode());
        conversation.setOriginalContent(content);
        conversation.setDesensitizedContent(DesensitizationUtil.desensitize(content));
        conversation.setStatus(ConversationStatus.PENDING_VALUATION.getCode());
        conversation.setIsDesensitized(0);
        conversation.setAuthorizedForSale(0);
        conversationMapper.insert(conversation);

        // Infer and set metadata
        updateConversationMetadata(conversation, content, title);

        List<ConversationRound> rounds = buildRounds(conversation.getId(), parsedRoundDrafts);
        for (ConversationRound round : rounds) {
            conversationRoundMapper.insert(round);
        }

        com.aidata.entity.User user = userMapper.selectById(userId);
        if (user != null) {
            int totalUploads = user.getTotalUploads() == null ? 0 : user.getTotalUploads();
            user.setTotalUploads(totalUploads + 1);
            userMapper.updateById(user);
        }

        ValuationResult valuationResult = null;
        try {
            valuationResult = ensureValuationResult(conversation);
        } catch (Exception e) {
            log.warn(
                    "Conversation uploaded but valuation generation failed. userId={}, conversationId={}",
                    userId,
                    conversation.getId(),
                    e
            );
        }

        log.info(
                "Conversation uploaded. userId={}, conversationId={}, platform={}, roundCount={}",
                userId,
                conversation.getId(),
                conversation.getAiPlatform(),
                rounds.size()
        );

        return convertToDetailVO(conversation, rounds, convertValuationToVO(valuationResult), true);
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
            throw new BusinessException("对话不存在");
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
            throw new BusinessException("对话不存在");
        }

        ValuationResult valuationResult = valuationResultMapper.selectByConversationId(conversationId);
        return convertToDetailVO(conversation, Collections.emptyList(), convertValuationToVO(valuationResult), false);
    }

    @Override
    @Transactional
    public ConversationExportResultVO exportConversationsAsJsonl(Long userId, ConversationExportDTO dto) {
        List<Long> conversationIds = dto == null || dto.getConversationIds() == null
                ? Collections.emptyList()
                : dto.getConversationIds().stream()
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        if (conversationIds.isEmpty()) {
            throw new BusinessException("请至少选择一条对话记录");
        }

        LambdaQueryWrapper<Conversation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Conversation::getUserId, userId)
                .in(Conversation::getId, conversationIds);
        List<Conversation> conversations = conversationMapper.selectList(wrapper);

        if (conversations.size() != conversationIds.size()) {
            throw new BusinessException("部分对话不存在或无权导出");
        }

        Map<Long, Conversation> conversationMap = conversations.stream()
                .collect(Collectors.toMap(Conversation::getId, conversation -> conversation));

        boolean authorizeForSale = dto != null && Boolean.TRUE.equals(dto.getAuthorizeForSale());
        LocalDateTime exportTime = LocalDateTime.now();
        StringBuilder jsonlBuilder = new StringBuilder();

        for (Long conversationId : conversationIds) {
            Conversation conversation = conversationMap.get(conversationId);
            List<ConversationRound> rounds = conversationRoundMapper.selectByConversationId(conversationId);
            ValuationResult valuationResult = ensureValuationResult(conversation);

            conversation.setAuthorizedForSale(authorizeForSale ? 1 : 0);
            conversation.setAuthorizedAt(authorizeForSale ? exportTime : null);
            conversation.setLastExportedAt(exportTime);
            conversationMapper.updateById(conversation);

            jsonlBuilder
                    .append(JsonlExportUtil.buildLine(conversation, rounds, valuationResult, authorizeForSale))
                    .append("\n");
        }

        log.info(
                "Conversations exported as JSONL. userId={}, conversationCount={}, authorizeForSale={}",
                userId,
                conversationIds.size(),
                authorizeForSale
        );

        return new ConversationExportResultVO(
                buildExportFilename(conversationIds.size(), authorizeForSale, exportTime),
                jsonlBuilder.toString().trim(),
                conversationIds.size(),
                authorizeForSale
        );
    }

    private List<ConversationRound> buildRounds(Long conversationId, List<ParsedRoundDraft> parsedRoundDrafts) {
        List<ConversationRound> rounds = new ArrayList<>();
        if (parsedRoundDrafts == null || parsedRoundDrafts.isEmpty()) {
            return rounds;
        }

        int roundNo = 1;
        for (ParsedRoundDraft parsedRoundDraft : parsedRoundDrafts) {
            if (!StringUtils.hasText(parsedRoundDraft.content())) {
                continue;
            }
            rounds.add(buildRound(conversationId, roundNo++, parsedRoundDraft.role(), parsedRoundDraft.content()));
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

    private List<ParsedRoundDraft> parseRoundDrafts(String content, String aiPlatform) {
        List<ParsedRoundDraft> structuredRounds = parseStructuredRounds(content, aiPlatform);
        if (!structuredRounds.isEmpty()) {
            return structuredRounds;
        }

        List<ParsedRoundDraft> transcriptRounds = parseTranscriptRounds(content, aiPlatform);
        if (!transcriptRounds.isEmpty()) {
            return transcriptRounds;
        }

        return Collections.singletonList(new ParsedRoundDraft("user", content.trim()));
    }

    private List<ParsedRoundDraft> parseStructuredRounds(String content, String aiPlatform) {
        String trimmedContent = content == null ? "" : content.trim();
        if (!StringUtils.hasText(trimmedContent)
                || (!trimmedContent.startsWith("{") && !trimmedContent.startsWith("["))) {
            return Collections.emptyList();
        }

        try {
            Object parsed = JSON.parse(trimmedContent);
            JSONArray messages = extractMessageArray(parsed);
            if (messages == null || messages.isEmpty()) {
                return Collections.emptyList();
            }

            List<ParsedRoundDraft> rounds = new ArrayList<>();
            for (Object item : messages) {
                if (!(item instanceof JSONObject messageObject)) {
                    continue;
                }

                String role = resolveRole(
                        firstNonBlank(
                                messageObject.getString("role"),
                                messageObject.getString("speaker"),
                                messageObject.getString("author"),
                                messageObject.getString("from"),
                                messageObject.getString("type")
                        ),
                        aiPlatform
                );
                String messageContent = extractMessageContent(messageObject);
                if (!StringUtils.hasText(messageContent)) {
                    continue;
                }

                rounds.add(new ParsedRoundDraft(role == null ? "user" : role, normalizeMessageContent(messageContent)));
            }

            return mergeAdjacentRounds(rounds);
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    private JSONArray extractMessageArray(Object parsed) {
        if (parsed instanceof JSONArray jsonArray) {
            return jsonArray;
        }
        if (!(parsed instanceof JSONObject jsonObject)) {
            return null;
        }

        for (String key : List.of("messages", "items", "data")) {
            JSONArray candidate = jsonObject.getJSONArray(key);
            if (candidate != null && !candidate.isEmpty()) {
                return candidate;
            }
        }
        return null;
    }

    private String extractMessageContent(JSONObject messageObject) {
        for (String key : List.of("content", "text", "message", "parts")) {
            String content = extractStringContent(messageObject.get(key));
            if (StringUtils.hasText(content)) {
                return content;
            }
        }
        return null;
    }

    private String extractStringContent(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof String text) {
            return text;
        }
        if (value instanceof JSONArray jsonArray) {
            List<String> parts = new ArrayList<>();
            for (Object item : jsonArray) {
                String text = extractStringContent(item);
                if (StringUtils.hasText(text)) {
                    parts.add(text.trim());
                }
            }
            return parts.isEmpty() ? null : String.join("\n", parts);
        }
        if (value instanceof JSONObject jsonObject) {
            for (String key : List.of("text", "content", "message", "parts")) {
                String text = extractStringContent(jsonObject.get(key));
                if (StringUtils.hasText(text)) {
                    return text;
                }
            }
        }
        return null;
    }

    private List<ParsedRoundDraft> parseTranscriptRounds(String content, String aiPlatform) {
        if (!StringUtils.hasText(content)) {
            return Collections.emptyList();
        }

        List<ParsedRoundDraft> rounds = new ArrayList<>();
        String currentRole = null;
        StringBuilder currentContent = new StringBuilder();

        for (String rawLine : content.split("\\r?\\n")) {
            String line = rawLine == null ? "" : rawLine.trim();
            if (line.isEmpty()) {
                continue;
            }

            ParsedLabel parsedLabel = parseRoleLabel(line, aiPlatform);
            if (parsedLabel != null) {
                appendDraft(rounds, currentRole, currentContent);
                currentRole = parsedLabel.role();
                currentContent = new StringBuilder(parsedLabel.content());
                continue;
            }

            if (currentRole == null) {
                currentRole = "user";
                currentContent = new StringBuilder(line);
            } else {
                if (currentContent.length() > 0) {
                    currentContent.append("\n");
                }
                currentContent.append(line);
            }
        }

        appendDraft(rounds, currentRole, currentContent);
        return mergeAdjacentRounds(rounds);
    }

    private ParsedLabel parseRoleLabel(String line, String aiPlatform) {
        String candidate = line.trim().replaceFirst("^[\\s>#*\\-\\d.)]+", "");
        int separatorIndex = findRoleSeparator(candidate);
        if (separatorIndex <= 0 || separatorIndex > 30) {
            return null;
        }

        String rawLabel = candidate.substring(0, separatorIndex).trim();
        String role = resolveRole(rawLabel, aiPlatform);
        if (role == null) {
            return null;
        }

        String messageContent = separatorIndex < candidate.length() - 1
                ? candidate.substring(separatorIndex + 1).trim()
                : "";
        return new ParsedLabel(role, messageContent);
    }

    private int findRoleSeparator(String line) {
        int englishColonIdx = line.indexOf(':');
        int chineseColonIdx = line.indexOf('：');
        if (englishColonIdx < 0) {
            return chineseColonIdx;
        }
        if (chineseColonIdx < 0) {
            return englishColonIdx;
        }
        return Math.min(englishColonIdx, chineseColonIdx);
    }

    private String resolveRole(String rawLabel, String aiPlatform) {
        String normalizedLabel = normalizeLabel(rawLabel);
        if (!StringUtils.hasText(normalizedLabel)) {
            return null;
        }
        if (USER_ROLE_LABELS.contains(normalizedLabel)) {
            return "user";
        }
        if (SYSTEM_ROLE_LABELS.contains(normalizedLabel)) {
            return "system";
        }
        if (ASSISTANT_ROLE_LABELS.contains(normalizedLabel)
                || startsWithAssistantPlatform(normalizedLabel)
                || matchesDynamicAssistantLabel(normalizedLabel, aiPlatform)) {
            return "assistant";
        }
        return null;
    }

    private boolean startsWithAssistantPlatform(String normalizedLabel) {
        for (String assistantPrefix : ASSISTANT_PLATFORM_PREFIXES) {
            if (normalizedLabel.equals(assistantPrefix) || normalizedLabel.startsWith(assistantPrefix)) {
                return true;
            }
        }
        return false;
    }

    private boolean matchesDynamicAssistantLabel(String normalizedLabel, String aiPlatform) {
        String normalizedPlatform = normalizeLabel(aiPlatform);
        if (!StringUtils.hasText(normalizedPlatform)) {
            return false;
        }
        return normalizedLabel.equals(normalizedPlatform)
                || normalizedLabel.startsWith(normalizedPlatform)
                || normalizedPlatform.startsWith(normalizedLabel);
    }

    private String normalizeLabel(String rawLabel) {
        if (!StringUtils.hasText(rawLabel)) {
            return "";
        }
        String normalized = rawLabel.trim().toLowerCase(Locale.ROOT);
        normalized = normalized.replace("【", "")
                .replace("】", "")
                .replace("[", "")
                .replace("]", "")
                .replace("(", "")
                .replace(")", "")
                .replace("（", "")
                .replace("）", "")
                .replace("*", "")
                .replace("`", "")
                .replace("|", "")
                .replace("#", "")
                .replace("@", "")
                .replace("_", "")
                .replace("-", "")
                .replace("/", "")
                .replace("\\", "");
        return normalized.replaceAll("\\s+", "");
    }

    private void appendDraft(List<ParsedRoundDraft> rounds, String role, StringBuilder contentBuilder) {
        if (!StringUtils.hasText(role) || contentBuilder == null || !StringUtils.hasText(contentBuilder.toString())) {
            return;
        }
        rounds.add(new ParsedRoundDraft(role, normalizeMessageContent(contentBuilder.toString())));
    }

    private List<ParsedRoundDraft> mergeAdjacentRounds(List<ParsedRoundDraft> rounds) {
        if (rounds.isEmpty()) {
            return rounds;
        }

        List<ParsedRoundDraft> merged = new ArrayList<>();
        for (ParsedRoundDraft round : rounds) {
            if (!StringUtils.hasText(round.content())) {
                continue;
            }

            if (!merged.isEmpty()) {
                ParsedRoundDraft previous = merged.get(merged.size() - 1);
                if (previous.role().equals(round.role())) {
                    merged.set(
                            merged.size() - 1,
                            new ParsedRoundDraft(previous.role(), previous.content() + "\n" + round.content())
                    );
                    continue;
                }
            }

            merged.add(round);
        }
        return merged;
    }

    private String normalizeMessageContent(String content) {
        if (!StringUtils.hasText(content)) {
            return "";
        }
        return content.replace("\r\n", "\n").replace("\r", "\n").trim();
    }

    private String normalizeContent(String content) {
        if (content == null) {
            return null;
        }
        return content.replace("\u0000", "").replace("\r\n", "\n").replace("\r", "\n").trim();
    }

    private String resolveAiPlatform(ConversationUploadDTO dto) {
        String aiPlatform = dto == null ? null : dto.getAiPlatform();
        return StringUtils.hasText(aiPlatform) ? aiPlatform.trim() : "Unknown";
    }

    private UploadType resolveUploadType(ConversationUploadDTO dto) {
        Integer uploadTypeCode = dto == null ? null : dto.getUploadType();
        return UploadType.fromCode(uploadTypeCode);
    }

    private String generateTitle(String content, List<ParsedRoundDraft> parsedRoundDrafts) {
        String candidate = parsedRoundDrafts == null
                ? null
                : parsedRoundDrafts.stream()
                .map(ParsedRoundDraft::content)
                .filter(StringUtils::hasText)
                .findFirst()
                .orElse(null);

        if (!StringUtils.hasText(candidate) && StringUtils.hasText(content)) {
            candidate = content.split("\\r?\\n")[0].trim();
        }

        if (!StringUtils.hasText(candidate)) {
            return "未命名对话";
        }

        String normalized = candidate.replaceAll("\\s+", " ").trim();
        if (normalized.length() > 24) {
            normalized = normalized.substring(0, 24) + "...";
        }
        return normalized;
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (StringUtils.hasText(value)) {
                return value;
            }
        }
        return null;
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

    private ConversationVO convertToDetailVO(
            Conversation conversation,
            List<ConversationRound> rounds,
            ValuationResultVO valuation,
            boolean includeOriginalContent
    ) {
        ConversationVO vo = createBaseVO(conversation, valuation);
        List<ConversationRound> safeRounds = rounds == null ? Collections.emptyList() : rounds;

        vo.setRoundCount(!safeRounds.isEmpty() ? safeRounds.size() : getRoundCount(conversation.getId()));
        vo.setContentPreview(buildPreview(
                includeOriginalContent ? conversation.getOriginalContent() : conversation.getDesensitizedContent(),
                140
        ));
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

        UploadType uploadType = UploadType.fromCode(conversation.getUploadType());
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

    private ValuationResult ensureValuationResult(Conversation conversation) {
        ValuationResult existing = valuationResultMapper.selectByConversationId(conversation.getId());
        if (existing != null) {
            return existing;
        }

        Map<String, Object> aiResult = aiValuationUtil.evaluate(conversation.getOriginalContent());
        aiResult.putIfAbsent("evaluationSummary", buildEvaluationSummary(aiResult));

        ValuationResult result = new ValuationResult();
        result.setConversationId(conversation.getId());
        result.setUserId(conversation.getUserId());
        result.setInfoDensityScore(extractInt(aiResult.get("infoDensityScore")));
        result.setLogicScore(extractInt(aiResult.get("logicScore")));
        result.setProfessionalScore(extractInt(aiResult.get("professionalScore")));
        result.setInnovationScore(extractInt(aiResult.get("innovationScore")));
        result.setCompletenessScore(extractInt(aiResult.get("completenessScore")));
        result.setTotalScore(extractInt(aiResult.get("totalScore")));
        result.setEstimatedPrice(convertToBigDecimal(aiResult.get("estimatedPrice")));
        result.setValuationDetail(JSON.toJSONString(aiResult));
        result.setStatus(ValuationStatus.PENDING.getCode());
        valuationResultMapper.insert(result);

        if (ConversationStatus.PENDING_VALUATION.getCode().equals(conversation.getStatus())) {
            conversation.setStatus(ConversationStatus.VALUATED.getCode());
            conversationMapper.updateById(conversation);
        }

        // Update quality score after valuation
        updateQualityScore(conversation, result);

        log.info(
                "Valuation auto-generated during export. userId={}, conversationId={}, totalScore={}",
                conversation.getUserId(),
                conversation.getId(),
                result.getTotalScore()
        );

        return result;
    }

    private String buildEvaluationSummary(Map<String, Object> aiResult) {
        return "自动导出评分，综合得分 " + extractInt(aiResult.get("totalScore"));
    }

    private int extractInt(Object value) {
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        return 0;
    }

    private BigDecimal convertToBigDecimal(Object value) {
        if (value instanceof BigDecimal) {
            return (BigDecimal) value;
        }
        if (value instanceof Number) {
            return BigDecimal.valueOf(((Number) value).doubleValue());
        }
        return BigDecimal.ZERO;
    }

    private String buildExportFilename(int conversationCount, boolean authorizeForSale, LocalDateTime exportTime) {
        String suffix = authorizeForSale ? "authorized" : "private";
        String timestamp = exportTime.format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        return "aitalkingtrade-" + suffix + "-" + conversationCount + "-" + timestamp + ".jsonl";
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

    private record ParsedRoundDraft(String role, String content) {
    }

    private record ParsedLabel(String role, String content) {
    }

    // ---- Metadata inference methods ----

    private static final java.util.Map<String, java.util.List<String>> DOMAIN_KEYWORDS = new java.util.LinkedHashMap<>();

    static {
        DOMAIN_KEYWORDS.put("git", java.util.Arrays.asList("git", "commit", "branch", "merge", "rebase", "ssh", "clone", "push", "pull", "remote"));
        DOMAIN_KEYWORDS.put("sql", java.util.Arrays.asList("sql", "mysql", "postgres", "select", "insert", "update", "delete", "join"));
        DOMAIN_KEYWORDS.put("coding", java.util.Arrays.asList("java", "python", "javascript", "typescript", "golang", "rust", "c++", "编程", "代码", "函数", "类", "接口"));
        DOMAIN_KEYWORDS.put("ai", java.util.Arrays.asList("ai", "模型", "训练", "推理", "prompt", "llm", "神经网络", "深度学习", "机器学习"));
        DOMAIN_KEYWORDS.put("data", java.util.Arrays.asList("数据", "csv", "json", "excel", "分析", "统计", "可视化", "图表"));
        DOMAIN_KEYWORDS.put("web", java.util.Arrays.asList("html", "css", "react", "vue", "angular", "前端", "后端", "api", "http", "restful"));
    }

    private String inferLanguage(String content) {
        long chineseCount = content.chars().filter(code -> code >= 0x4E00 && code <= 0x9FFF).count();
        long englishCount = content.chars().filter(code -> (code >= 'a' && code <= 'z') || (code >= 'A' && code <= 'Z')).count();
        if (chineseCount == 0 && englishCount == 0) {
            return "unknown";
        }
        if (chineseCount > 0 && englishCount > 0) {
            return chineseCount >= englishCount ? "zh" : "en";
        }
        return chineseCount > 0 ? "zh" : "en";
    }

    private String inferDomain(String content, String title) {
        String source = (title == null ? "" : title) + "\n" + (content == null ? "" : content);
        String lowerSource = source.toLowerCase();
        for (java.util.Map.Entry<String, java.util.List<String>> entry : DOMAIN_KEYWORDS.entrySet()) {
            for (String keyword : entry.getValue()) {
                if (lowerSource.contains(keyword.toLowerCase())) {
                    return entry.getKey();
                }
            }
        }
        return "general";
    }

    private String buildTagsJson(String domain, String language, String aiPlatform) {
        java.util.List<String> tags = new java.util.ArrayList<>();
        if (domain != null && !"general".equals(domain)) {
            tags.add(domain);
        }
        if (language != null && !"unknown".equals(language)) {
            tags.add(language.equals("zh") ? "中文" : "English");
        }
        if (aiPlatform != null && !aiPlatform.isEmpty()) {
            tags.add(aiPlatform);
        }
        return JSON.toJSONString(tags);
    }

    private void updateConversationMetadata(Conversation conversation, String content, String title) {
        String language = inferLanguage(content);
        String domain = inferDomain(content, title);
        String tags = buildTagsJson(domain, language, conversation.getAiPlatform());
        conversation.setLanguage(language);
        conversation.setDomain(domain);
        conversation.setTags(tags);
        conversationMapper.updateById(conversation);
    }

    private void updateQualityScore(Conversation conversation, ValuationResult valuationResult) {
        if (valuationResult != null && valuationResult.getTotalScore() != null) {
            BigDecimal score = BigDecimal.valueOf(valuationResult.getTotalScore())
                    .divide(BigDecimal.valueOf(100), 2, java.math.RoundingMode.HALF_UP);
            conversation.setQualityScore(score);
            conversationMapper.updateById(conversation);
        }
    }

    @Override
    public List<ConversationVO> getDatasetList(String domain, String language, Double minQuality, Boolean authorized, int limit) {
        LambdaQueryWrapper<Conversation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Conversation::getStatus, ConversationStatus.ON_SALE.getCode());

        if (domain != null && !domain.isEmpty()) {
            wrapper.eq(Conversation::getDomain, domain);
        }
        if (language != null && !language.isEmpty()) {
            wrapper.eq(Conversation::getLanguage, language);
        }
        if (minQuality != null) {
            wrapper.ge(Conversation::getQualityScore, BigDecimal.valueOf(minQuality));
        }
        if (Boolean.TRUE.equals(authorized)) {
            wrapper.eq(Conversation::getAuthorizedForSale, 1);
        }

        wrapper.orderByDesc(Conversation::getQualityScore);
        wrapper.last("LIMIT " + Math.min(Math.max(limit, 1), 500));

        List<Conversation> conversations = conversationMapper.selectList(wrapper);
        Map<Long, ValuationResultVO> valuationMap = buildValuationMap(conversations);

        return conversations.stream()
                .map(c -> convertToSummaryVO(c, valuationMap.get(c.getId()), true))
                .collect(Collectors.toList());
    }
}