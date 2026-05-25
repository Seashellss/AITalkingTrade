package com.aidata.service;

import com.aidata.dto.ListingPublishDTO;
import com.aidata.dto.PurchaseIntentCreateDTO;
import com.aidata.vo.ListingVO;

import com.aidata.vo.PurchaseIntentVO;

import java.util.List;

public interface ListingService {

    ListingVO publishListing(Long userId, ListingPublishDTO dto);

    ListingVO getOwnListingByConversation(Long userId, Long conversationId);

    List<ListingVO> getMarketListings();

    ListingVO getMarketListingDetail(Long listingId);

    void createPurchaseIntent(PurchaseIntentCreateDTO dto);

    List<ListingVO> getMyListings(Long userId);

    List<PurchaseIntentVO> getMyPurchaseIntents(Long userId);
}
