package com.aidata.service.impl;

import com.aidata.dto.ListingPublishDTO;
import com.aidata.dto.PurchaseIntentCreateDTO;
import com.aidata.entity.Conversation;
import com.aidata.entity.Listing;
import com.aidata.entity.PurchaseIntent;
import com.aidata.entity.User;
import com.aidata.entity.ValuationResult;
import com.aidata.enums.ConversationStatus;
import com.aidata.enums.ListingStatus;
import com.aidata.enums.PurchaseIntentStatus;
import com.aidata.enums.ValuationStatus;
import com.aidata.exception.BusinessException;
import com.aidata.mapper.ConversationMapper;
import com.aidata.mapper.ConversationRoundMapper;
import com.aidata.mapper.ListingMapper;
import com.aidata.mapper.PurchaseIntentMapper;
import com.aidata.mapper.UserMapper;
import com.aidata.mapper.ValuationResultMapper;
import com.aidata.service.ListingService;
import com.aidata.vo.ListingVO;
import com.aidata.vo.PurchaseIntentVO;
import com.aidata.vo.ValuationResultVO;
import com.alibaba.fastjson2.JSON;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Slf4j
@Service
public class ListingServiceImpl implements ListingService {

    @Autowired
    private ListingMapper listingMapper;

    @Autowired
    private PurchaseIntentMapper purchaseIntentMapper;

    @Autowired
    private ConversationMapper conversationMapper;

    @Autowired
    private ConversationRoundMapper conversationRoundMapper;

    @Autowired
    private ValuationResultMapper valuationResultMapper;

    @Autowired
    private UserMapper userMapper;

    @Override
    @Transactional
    public ListingVO publishListing(Long userId, ListingPublishDTO dto) {
        if (dto == null || dto.getConversationId() == null) {
            throw new BusinessException("Conversation is required for publishing.");
        }

        Conversation conversation = conversationMapper.selectById(dto.getConversationId());
        if (conversation == null || !Objects.equals(conversation.getUserId(), userId)) {
            throw new BusinessException("Conversation not found.");
        }

        ValuationResult valuationResult = valuationResultMapper.selectByConversationId(conversation.getId());
        if (valuationResult == null) {
            throw new BusinessException("Please generate valuation before publishing.");
        }
        if (!ValuationStatus.ACCEPTED.getCode().equals(valuationResult.getStatus())) {
            throw new BusinessException("Please confirm the valuation before publishing.");
        }
        if (!Objects.equals(conversation.getAuthorizedForSale(), 1)) {
            throw new BusinessException("Please authorize the conversation for sale before publishing.");
        }

        Listing listing = listingMapper.selectByConversationId(conversation.getId());
        boolean created = listing == null;
        if (listing == null) {
            listing = new Listing();
            listing.setConversationId(conversation.getId());
            listing.setSellerUserId(userId);
            listing.setIntentCount(0);
        }

        listing.setTitle(resolveListingTitle(dto, listing, conversation));
        listing.setSummary(resolveListingSummary(dto, listing, conversation));
        listing.setCategory(resolveListingCategory(dto, listing, conversation));
        listing.setTags(resolveListingTags(dto, listing, conversation));
        listing.setUseCase(resolveUseCase(dto, listing));
        listing.setDeliveryFormat("JSONL");
        listing.setAskPrice(resolveAskPrice(dto, listing, valuationResult));
        listing.setQualityScore(calculateQualityScore(valuationResult));
        listing.setRoundCount(resolveRoundCount(conversation.getId(), listing.getRoundCount()));
        listing.setStatus(ListingStatus.PUBLISHED.getCode());
        listing.setPublishedAt(created || listing.getPublishedAt() == null ? LocalDateTime.now() : listing.getPublishedAt());

        if (created) {
            listingMapper.insert(listing);
        } else {
            listingMapper.updateById(listing);
        }

        conversation.setStatus(ConversationStatus.ON_SALE.getCode());
        conversation.setIsDesensitized(1);
        conversationMapper.updateById(conversation);

        log.info(String.format(
                "Listing published. userId=%s, conversationId=%s, listingId=%s, askPrice=%s",
                userId,
                conversation.getId(),
                listing.getId(),
                listing.getAskPrice()
        ));

        return buildListingVO(listing, conversation, valuationResult, userMapper.selectById(userId), true);
    }

    @Override
    public ListingVO getOwnListingByConversation(Long userId, Long conversationId) {
        Conversation conversation = conversationMapper.selectById(conversationId);
        if (conversation == null || !Objects.equals(conversation.getUserId(), userId)) {
            throw new BusinessException("Conversation not found.");
        }

        Listing listing = listingMapper.selectByConversationId(conversationId);
        if (listing == null) {
            return null;
        }

        ValuationResult valuationResult = valuationResultMapper.selectByConversationId(conversationId);
        User seller = userMapper.selectById(userId);
        return buildListingVO(listing, conversation, valuationResult, seller, true);
    }

    @Override
    public List<ListingVO> getMarketListings() {
        List<Listing> listings = listingMapper.selectByStatus(ListingStatus.PUBLISHED.getCode());
        if (listings == null || listings.isEmpty()) {
            return Collections.emptyList();
        }

        ListingContext context = buildContext(listings);
        return listings.stream()
                .map(listing -> buildListingVO(
                        listing,
                        context.conversationMap.get(listing.getConversationId()),
                        context.valuationMap.get(listing.getConversationId()),
                        context.userMap.get(listing.getSellerUserId()),
                        false
                ))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    @Override
    public ListingVO getMarketListingDetail(Long listingId) {
        Listing listing = listingMapper.selectById(listingId);
        if (listing == null || !ListingStatus.PUBLISHED.getCode().equals(listing.getStatus())) {
            throw new BusinessException("Listing not found.");
        }

        Conversation conversation = conversationMapper.selectById(listing.getConversationId());
        ValuationResult valuationResult = valuationResultMapper.selectByConversationId(listing.getConversationId());
        User seller = userMapper.selectById(listing.getSellerUserId());
        return buildListingVO(listing, conversation, valuationResult, seller, true);
    }

    @Override
    @Transactional
    public void createPurchaseIntent(PurchaseIntentCreateDTO dto) {
        if (dto == null || dto.getListingId() == null) {
            throw new BusinessException("Listing is required.");
        }
        if (!StringUtils.hasText(dto.getBuyerName())) {
            throw new BusinessException("Please provide your name.");
        }
        if (!StringUtils.hasText(dto.getBuyerEmail())) {
            throw new BusinessException("Please provide your email.");
        }

        Listing listing = listingMapper.selectById(dto.getListingId());
        if (listing == null || !ListingStatus.PUBLISHED.getCode().equals(listing.getStatus())) {
            throw new BusinessException("Listing is no longer available.");
        }

        PurchaseIntent intent = new PurchaseIntent();
        intent.setListingId(listing.getId());
        intent.setConversationId(listing.getConversationId());
        intent.setSellerUserId(listing.getSellerUserId());
        intent.setBuyerName(dto.getBuyerName().trim());
        intent.setBuyerEmail(dto.getBuyerEmail().trim());
        intent.setBuyerOrg(trimToNull(dto.getBuyerOrg()));
        intent.setUseCase(trimToNull(dto.getUseCase()));
        intent.setMessage(trimToNull(dto.getMessage()));
        intent.setStatus(PurchaseIntentStatus.PENDING.getCode());
        purchaseIntentMapper.insert(intent);

        listing.setIntentCount((listing.getIntentCount() == null ? 0 : listing.getIntentCount()) + 1);
        listing.setLastInquiredAt(LocalDateTime.now());
        listingMapper.updateById(listing);

        log.info(String.format(
                "Purchase intent submitted. listingId=%s, conversationId=%s, buyerEmail=%s",
                listing.getId(),
                listing.getConversationId(),
                intent.getBuyerEmail()
        ));
    }


    @Override
    public List<ListingVO> getMyListings(Long userId) {
        List<Listing> listings = listingMapper.selectBySellerUserId(userId);
        if (listings == null || listings.isEmpty()) {
            return Collections.emptyList();
        }
        ListingContext ctx = buildContext(listings);
        return listings.stream()
                .map(listing -> {
                    Conversation conversation = ctx.conversationMap().get(listing.getConversationId());
                    ValuationResult valuation = ctx.valuationMap().get(listing.getConversationId());
                    User seller = ctx.userMap().get(listing.getSellerUserId());
                    return buildListingVO(listing, conversation, valuation, seller, false);
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    @Override
    public List<PurchaseIntentVO> getMyPurchaseIntents(Long userId) {
        List<PurchaseIntent> intents = purchaseIntentMapper.selectBySellerUserId(userId);
        if (intents == null || intents.isEmpty()) {
            return Collections.emptyList();
        }
        return intents.stream()
                .map(this::buildPurchaseIntentVO)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    private PurchaseIntentVO buildPurchaseIntentVO(PurchaseIntent intent) {
        if (intent == null) {
            return null;
        }
        PurchaseIntentVO vo = new PurchaseIntentVO();
        BeanUtils.copyProperties(intent, vo);
        PurchaseIntentStatus status = PurchaseIntentStatus.PENDING;
        for (PurchaseIntentStatus s : PurchaseIntentStatus.values()) {
            if (s.getCode().equals(intent.getStatus())) {
                status = s;
                break;
            }
        }
        vo.setStatusDesc(status.getDesc());
        Listing listing = listingMapper.selectById(intent.getListingId());
        if (listing != null) {
            vo.setListingTitle(listing.getTitle());
        }
        return vo;
    }

    private ListingContext buildContext(List<Listing> listings) {
        List<Long> conversationIds = listings.stream()
                .map(Listing::getConversationId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        List<Long> sellerIds = listings.stream()
                .map(Listing::getSellerUserId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        Map<Long, Conversation> conversationMap = conversationIds.isEmpty()
                ? Collections.emptyMap()
                : conversationMapper.selectBatchIds(conversationIds).stream()
                .collect(Collectors.toMap(Conversation::getId, conversation -> conversation));

        Map<Long, ValuationResult> valuationMap = conversationIds.isEmpty()
                ? Collections.emptyMap()
                : valuationResultMapper.selectByConversationIds(conversationIds).stream()
                .collect(Collectors.toMap(
                        ValuationResult::getConversationId,
                        valuation -> valuation,
                        (left, right) -> left,
                        LinkedHashMap::new
                ));

        Map<Long, User> userMap = sellerIds.isEmpty()
                ? Collections.emptyMap()
                : userMapper.selectBatchIds(sellerIds).stream()
                .collect(Collectors.toMap(User::getId, user -> user));

        return new ListingContext(conversationMap, valuationMap, userMap);
    }

    private ListingVO buildListingVO(
            Listing listing,
            Conversation conversation,
            ValuationResult valuationResult,
            User seller,
            boolean includeFullContent
    ) {
        if (listing == null || conversation == null) {
            return null;
        }

        ListingVO vo = new ListingVO();
        BeanUtils.copyProperties(listing, vo);
        vo.setStatusDesc(ListingStatus.fromCode(listing.getStatus()).getDesc());
        vo.setTags(parseTags(listing.getTags()));
        vo.setAiPlatform(conversation.getAiPlatform());
        vo.setContentPreview(buildPreview(conversation.getDesensitizedContent(), 160));
        vo.setDesensitizedContent(includeFullContent ? conversation.getDesensitizedContent() : null);
        vo.setSellerDisplayName(resolveSellerDisplayName(seller));
        vo.setValuation(convertValuationToVO(valuationResult));
        return vo;
    }

    private String resolveListingTitle(ListingPublishDTO dto, Listing listing, Conversation conversation) {
        String title = trimToNull(dto.getTitle());
        if (title != null) {
            return title;
        }
        if (listing != null && StringUtils.hasText(listing.getTitle())) {
            return listing.getTitle();
        }
        if (StringUtils.hasText(conversation.getTitle())) {
            return conversation.getTitle().trim();
        }
        return "Untitled conversation asset";
    }

    private String resolveListingSummary(ListingPublishDTO dto, Listing listing, Conversation conversation) {
        String summary = trimToNull(dto.getSummary());
        if (summary != null) {
            return summary;
        }
        if (listing != null && StringUtils.hasText(listing.getSummary())) {
            return listing.getSummary();
        }
        return buildPreview(conversation.getDesensitizedContent(), 220);
    }

    private String resolveListingCategory(ListingPublishDTO dto, Listing listing, Conversation conversation) {
        String category = trimToNull(dto.getCategory());
        if (category != null) {
            return category;
        }
        if (listing != null && StringUtils.hasText(listing.getCategory())) {
            return listing.getCategory();
        }
        String platform = trimToNull(conversation.getAiPlatform());
        return platform != null ? platform + " Workflow" : "General";
    }

    private String resolveListingTags(ListingPublishDTO dto, Listing listing, Conversation conversation) {
        List<String> tags = normalizeTags(dto.getTags());
        if (!tags.isEmpty()) {
            return String.join(",", tags);
        }
        if (listing != null && StringUtils.hasText(listing.getTags())) {
            return listing.getTags();
        }

        List<String> fallbackTags = new ArrayList<>();
        if (StringUtils.hasText(conversation.getAiPlatform())) {
            fallbackTags.add(conversation.getAiPlatform().trim());
        }
        fallbackTags.add("Conversation");
        return String.join(",", fallbackTags);
    }

    private String resolveUseCase(ListingPublishDTO dto, Listing listing) {
        String useCase = trimToNull(dto.getUseCase());
        if (useCase != null) {
            return useCase;
        }
        if (listing != null && StringUtils.hasText(listing.getUseCase())) {
            return listing.getUseCase();
        }
        return "Fine-tuning, eval benchmarks, internal knowledge workflows";
    }

    private BigDecimal resolveAskPrice(ListingPublishDTO dto, Listing listing, ValuationResult valuationResult) {
        if (dto.getAskPrice() != null && dto.getAskPrice().compareTo(BigDecimal.ZERO) > 0) {
            return dto.getAskPrice().setScale(2, RoundingMode.HALF_UP);
        }
        if (listing != null && listing.getAskPrice() != null && listing.getAskPrice().compareTo(BigDecimal.ZERO) > 0) {
            return listing.getAskPrice();
        }
        if (valuationResult != null
                && valuationResult.getEstimatedPrice() != null
                && valuationResult.getEstimatedPrice().compareTo(BigDecimal.ZERO) > 0) {
            return valuationResult.getEstimatedPrice().setScale(2, RoundingMode.HALF_UP);
        }
        return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal calculateQualityScore(ValuationResult valuationResult) {
        if (valuationResult == null || valuationResult.getTotalScore() == null) {
            return null;
        }
        return BigDecimal.valueOf(valuationResult.getTotalScore())
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }

    private Integer resolveRoundCount(Long conversationId, Integer existing) {
        Integer counted = conversationRoundMapper.countByConversationId(conversationId);
        if (counted != null) {
            return counted;
        }
        return existing != null ? existing : 0;
    }

    private String resolveSellerDisplayName(User seller) {
        if (seller == null) {
            return "Anonymous contributor";
        }
        if (StringUtils.hasText(seller.getNickname())) {
            return seller.getNickname().trim();
        }
        if (StringUtils.hasText(seller.getAccount())) {
            return seller.getAccount().trim();
        }
        return "Contributor #" + seller.getId();
    }

    private List<String> parseTags(String rawTags) {
        if (!StringUtils.hasText(rawTags)) {
            return Collections.emptyList();
        }
        return normalizeTags(rawTags);
    }

    private List<String> normalizeTags(String rawTags) {
        if (!StringUtils.hasText(rawTags)) {
            return Collections.emptyList();
        }
        return List.of(rawTags.split("[,，]")).stream()
                .map(this::trimToNull)
                .filter(Objects::nonNull)
                .distinct()
                .limit(8)
                .collect(Collectors.toList());
    }

    private String trimToNull(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }

    private String buildPreview(String content, int maxLength) {
        if (!StringUtils.hasText(content)) {
            return "";
        }
        String normalized = content.replace("\r", " ").replace("\n", " ").trim();
        return normalized.length() <= maxLength ? normalized : normalized.substring(0, maxLength) + "...";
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

    private record ListingContext(
            Map<Long, Conversation> conversationMap,
            Map<Long, ValuationResult> valuationMap,
            Map<Long, User> userMap
    ) {
    }
}
