package com.aidata.controller;

import com.aidata.dto.ListingPublishDTO;
import com.aidata.dto.PurchaseIntentCreateDTO;
import com.aidata.service.ListingService;
import com.aidata.vo.ListingVO;
import com.aidata.vo.PurchaseIntentVO;
import com.aidata.vo.ResultVO;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/listing")
public class ListingController {

    @Autowired
    private ListingService listingService;

    @PostMapping("/publish")
    public ResultVO<ListingVO> publish(HttpServletRequest request, @RequestBody ListingPublishDTO dto) {
        Long userId = (Long) request.getAttribute("userId");
        return ResultVO.success(listingService.publishListing(userId, dto));
    }

    @GetMapping("/conversation/{conversationId}")
    public ResultVO<ListingVO> getOwnListingByConversation(
            HttpServletRequest request,
            @PathVariable("conversationId") Long conversationId
    ) {
        Long userId = (Long) request.getAttribute("userId");
        return ResultVO.success(listingService.getOwnListingByConversation(userId, conversationId));
    }

    @GetMapping("/market")
    public ResultVO<List<ListingVO>> marketList() {
        return ResultVO.success(listingService.getMarketListings());
    }

    @GetMapping("/market/{id}")
    public ResultVO<ListingVO> marketDetail(@PathVariable("id") Long id) {
        return ResultVO.success(listingService.getMarketListingDetail(id));
    }

    @PostMapping("/intent")
    public ResultVO<Void> createIntent(@RequestBody PurchaseIntentCreateDTO dto) {
        listingService.createPurchaseIntent(dto);
        return ResultVO.success();
    }

    @GetMapping("/my")
    public ResultVO<List<ListingVO>> myListingList(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        return ResultVO.success(listingService.getMyListings(userId));
    }

    @GetMapping("/my/intents")
    public ResultVO<List<PurchaseIntentVO>> myPurchaseIntents(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        return ResultVO.success(listingService.getMyPurchaseIntents(userId));
    }
}
