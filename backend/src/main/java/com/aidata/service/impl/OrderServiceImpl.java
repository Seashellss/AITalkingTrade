package com.aidata.service.impl;

import com.aidata.config.TradeProperties;
import com.aidata.dto.OrderCreateDTO;
import com.aidata.entity.Listing;
import com.aidata.entity.Order;
import com.aidata.entity.OrderItem;
import com.aidata.enums.ListingStatus;
import com.aidata.enums.OrderStatus;
import com.aidata.exception.BusinessException;
import com.aidata.mapper.ListingMapper;
import com.aidata.mapper.OrderItemMapper;
import com.aidata.mapper.OrderMapper;
import com.aidata.service.OrderService;
import com.aidata.vo.OrderItemVO;
import com.aidata.vo.OrderVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
public class OrderServiceImpl implements OrderService {

    @Autowired
    private OrderMapper orderMapper;

    @Autowired
    private OrderItemMapper orderItemMapper;

    @Autowired
    private ListingMapper listingMapper;

    @Autowired
    private TradeProperties tradeProperties;

    @Override
    @Transactional
    public OrderVO createOrder(Long buyerUserId, OrderCreateDTO dto) {
        if (buyerUserId == null) {
            throw new BusinessException("请先登录");
        }
        List<Long> listingIds = normalizeListingIds(dto);
        if (listingIds.isEmpty()) {
            throw new BusinessException("请至少选择一个数据集");
        }

        List<Listing> listings = listingMapper.selectBatchIds(listingIds);
        if (listings.size() != listingIds.size()) {
            throw new BusinessException("商品不存在或已下架");
        }
        Map<Long, Listing> listingMap = listings.stream()
                .collect(Collectors.toMap(Listing::getId, listing -> listing));

        BigDecimal feeRate = tradeProperties.getPlatformFeeRate();
        BigDecimal totalAmount = BigDecimal.ZERO;
        List<OrderItem> items = new ArrayList<>(listingIds.size());

        for (Long listingId : listingIds) {
            Listing listing = listingMap.get(listingId);
            if (listing == null || !ListingStatus.PUBLISHED.getCode().equals(listing.getStatus())) {
                throw new BusinessException("商品不存在或已下架");
            }
            if (Objects.equals(listing.getSellerUserId(), buyerUserId)) {
                throw new BusinessException("不能购买自己上架的数据");
            }

            BigDecimal unitPrice = listing.getAskPrice() == null
                    ? BigDecimal.ZERO
                    : listing.getAskPrice().setScale(2, RoundingMode.HALF_UP);
            BigDecimal platformFee = unitPrice.multiply(feeRate).setScale(2, RoundingMode.HALF_UP);
            BigDecimal sellerAmount = unitPrice.subtract(platformFee).setScale(2, RoundingMode.HALF_UP);

            OrderItem item = new OrderItem();
            item.setListingId(listing.getId());
            item.setConversationId(listing.getConversationId());
            item.setSellerUserId(listing.getSellerUserId());
            item.setTitleSnapshot(listing.getTitle());
            item.setUnitPrice(unitPrice);
            item.setPlatformFee(platformFee);
            item.setSellerAmount(sellerAmount);
            items.add(item);

            totalAmount = totalAmount.add(unitPrice);
        }

        LocalDateTime now = LocalDateTime.now();
        Order order = new Order();
        order.setBuyerUserId(buyerUserId);
        order.setStatus(OrderStatus.PENDING_PAYMENT.getCode());
        order.setTotalAmount(totalAmount.setScale(2, RoundingMode.HALF_UP));
        order.setCurrency(tradeProperties.getDefaultCurrency());
        order.setExpiresAt(now.plusMinutes(tradeProperties.getOrderExpireMinutes()));
        orderMapper.insert(order);

        for (OrderItem item : items) {
            item.setOrderId(order.getId());
            orderItemMapper.insert(item);
        }

        log.info(
                "Order created. orderId={}, buyerUserId={}, items={}, totalAmount={}",
                order.getId(),
                buyerUserId,
                items.size(),
                order.getTotalAmount()
        );

        return convertToVO(order, items);
    }

    @Override
    public OrderVO getOrderDetail(Long buyerUserId, Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null || !Objects.equals(order.getBuyerUserId(), buyerUserId)) {
            throw new BusinessException("订单不存在");
        }
        List<OrderItem> items = orderItemMapper.selectByOrderId(orderId);
        return convertToVO(order, items);
    }

    @Override
    public List<OrderVO> listMyOrders(Long buyerUserId) {
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Order::getBuyerUserId, buyerUserId)
                .orderByDesc(Order::getCreatedAt);
        List<Order> orders = orderMapper.selectList(wrapper);
        if (orders.isEmpty()) {
            return Collections.emptyList();
        }

        List<Long> orderIds = orders.stream().map(Order::getId).collect(Collectors.toList());
        LambdaQueryWrapper<OrderItem> itemWrapper = new LambdaQueryWrapper<>();
        itemWrapper.in(OrderItem::getOrderId, orderIds);
        Map<Long, List<OrderItem>> itemsByOrderId = orderItemMapper.selectList(itemWrapper).stream()
                .collect(Collectors.groupingBy(OrderItem::getOrderId, LinkedHashMap::new, Collectors.toList()));

        return orders.stream()
                .map(order -> convertToVO(order, itemsByOrderId.getOrDefault(order.getId(), Collections.emptyList())))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void cancelOrder(Long buyerUserId, Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null || !Objects.equals(order.getBuyerUserId(), buyerUserId)) {
            throw new BusinessException("订单不存在");
        }
        if (!OrderStatus.PENDING_PAYMENT.getCode().equals(order.getStatus())) {
            throw new BusinessException("只有待支付订单可以取消");
        }
        order.setStatus(OrderStatus.CANCELLED.getCode());
        orderMapper.updateById(order);
        log.info("Order cancelled by buyer. orderId={}, buyerUserId={}", orderId, buyerUserId);
    }

    @Override
    public int expirePendingOrders() {
        int affected = orderMapper.markPendingExpired();
        if (affected > 0) {
            log.info("Expired {} pending orders.", affected);
        }
        return affected;
    }

    private List<Long> normalizeListingIds(OrderCreateDTO dto) {
        if (dto == null || dto.getListingIds() == null) {
            return Collections.emptyList();
        }
        return dto.getListingIds().stream()
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
    }

    private OrderVO convertToVO(Order order, List<OrderItem> items) {
        OrderVO vo = new OrderVO();
        BeanUtils.copyProperties(order, vo);
        vo.setStatusDesc(OrderStatus.fromCode(order.getStatus()).getDesc());
        vo.setItems(items == null
                ? Collections.emptyList()
                : items.stream().map(this::convertItemToVO).collect(Collectors.toList()));
        return vo;
    }

    private OrderItemVO convertItemToVO(OrderItem item) {
        OrderItemVO vo = new OrderItemVO();
        BeanUtils.copyProperties(item, vo);
        return vo;
    }
}
