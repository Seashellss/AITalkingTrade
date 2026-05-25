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
import com.aidata.vo.OrderVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceImplTest {

    @Mock
    private OrderMapper orderMapper;

    @Mock
    private OrderItemMapper orderItemMapper;

    @Mock
    private ListingMapper listingMapper;

    @InjectMocks
    private OrderServiceImpl orderService;

    private TradeProperties tradeProperties;

    @BeforeEach
    void setUp() {
        tradeProperties = new TradeProperties();
        tradeProperties.setPlatformFeeRate(new BigDecimal("0.10"));
        tradeProperties.setDefaultCurrency("CNY");
        tradeProperties.setOrderExpireMinutes(30);
        org.springframework.test.util.ReflectionTestUtils.setField(orderService, "tradeProperties", tradeProperties);
    }

    @Test
    void createOrderShouldComputeAmountsAndPersist() {
        Listing listing = publishedListing(10L, 99L, new BigDecimal("100.00"));
        when(listingMapper.selectBatchIds(anyList())).thenReturn(List.of(listing));

        doAnswer(invocation -> {
            Order order = invocation.getArgument(0);
            order.setId(1L);
            order.setCreatedAt(LocalDateTime.now());
            return 1;
        }).when(orderMapper).insert(any(Order.class));

        OrderCreateDTO dto = new OrderCreateDTO();
        dto.setListingIds(List.of(10L, 10L));

        OrderVO result = orderService.createOrder(7L, dto);

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getStatus()).isEqualTo(OrderStatus.PENDING_PAYMENT.getCode());
        assertThat(result.getStatusDesc()).isEqualTo("待支付");
        assertThat(result.getTotalAmount()).isEqualByComparingTo("100.00");
        assertThat(result.getCurrency()).isEqualTo("CNY");
        assertThat(result.getItems()).hasSize(1);

        ArgumentCaptor<OrderItem> itemCaptor = ArgumentCaptor.forClass(OrderItem.class);
        verify(orderItemMapper).insert(itemCaptor.capture());
        OrderItem inserted = itemCaptor.getValue();
        assertThat(inserted.getUnitPrice()).isEqualByComparingTo("100.00");
        assertThat(inserted.getPlatformFee()).isEqualByComparingTo("10.00");
        assertThat(inserted.getSellerAmount()).isEqualByComparingTo("90.00");
        assertThat(inserted.getOrderId()).isEqualTo(1L);

        ArgumentCaptor<Order> orderCaptor = ArgumentCaptor.forClass(Order.class);
        verify(orderMapper).insert(orderCaptor.capture());
        assertThat(orderCaptor.getValue().getExpiresAt()).isAfter(LocalDateTime.now().plusMinutes(29));
    }

    @Test
    void createOrderShouldRejectEmptyListings() {
        OrderCreateDTO dto = new OrderCreateDTO();
        dto.setListingIds(Collections.emptyList());

        assertThatThrownBy(() -> orderService.createOrder(7L, dto))
                .isInstanceOf(BusinessException.class)
                .hasMessage("请至少选择一个数据集");
    }

    @Test
    void createOrderShouldRejectMissingBuyerId() {
        OrderCreateDTO dto = new OrderCreateDTO();
        dto.setListingIds(List.of(1L));
        assertThatThrownBy(() -> orderService.createOrder(null, dto))
                .isInstanceOf(BusinessException.class)
                .hasMessage("请先登录");
    }

    @Test
    void createOrderShouldRejectMissingListings() {
        when(listingMapper.selectBatchIds(anyList())).thenReturn(Collections.emptyList());

        OrderCreateDTO dto = new OrderCreateDTO();
        dto.setListingIds(List.of(10L));

        assertThatThrownBy(() -> orderService.createOrder(7L, dto))
                .isInstanceOf(BusinessException.class)
                .hasMessage("商品不存在或已下架");
    }

    @Test
    void createOrderShouldRejectNonPublishedListing() {
        Listing listing = publishedListing(10L, 99L, new BigDecimal("50"));
        listing.setStatus(ListingStatus.OFF_SALE.getCode());
        when(listingMapper.selectBatchIds(anyList())).thenReturn(List.of(listing));

        OrderCreateDTO dto = new OrderCreateDTO();
        dto.setListingIds(List.of(10L));

        assertThatThrownBy(() -> orderService.createOrder(7L, dto))
                .isInstanceOf(BusinessException.class)
                .hasMessage("商品不存在或已下架");
        verify(orderMapper, never()).insert(any(Order.class));
    }

    @Test
    void createOrderShouldRejectSelfPurchase() {
        Listing listing = publishedListing(10L, 7L, new BigDecimal("50"));
        when(listingMapper.selectBatchIds(anyList())).thenReturn(List.of(listing));

        OrderCreateDTO dto = new OrderCreateDTO();
        dto.setListingIds(List.of(10L));

        assertThatThrownBy(() -> orderService.createOrder(7L, dto))
                .isInstanceOf(BusinessException.class)
                .hasMessage("不能购买自己上架的数据");
    }

    @Test
    void getOrderDetailShouldRejectForeignOrder() {
        Order order = newOrder(99L, 5L, OrderStatus.PENDING_PAYMENT);
        when(orderMapper.selectById(99L)).thenReturn(order);

        assertThatThrownBy(() -> orderService.getOrderDetail(7L, 99L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("订单不存在");
    }

    @Test
    void getOrderDetailShouldReturnVOWithItems() {
        Order order = newOrder(99L, 7L, OrderStatus.PENDING_PAYMENT);
        when(orderMapper.selectById(99L)).thenReturn(order);

        OrderItem item = new OrderItem();
        item.setId(1L);
        item.setOrderId(99L);
        item.setListingId(10L);
        item.setUnitPrice(new BigDecimal("9.99"));
        when(orderItemMapper.selectByOrderId(99L)).thenReturn(List.of(item));

        OrderVO vo = orderService.getOrderDetail(7L, 99L);
        assertThat(vo.getId()).isEqualTo(99L);
        assertThat(vo.getItems()).hasSize(1);
        assertThat(vo.getItems().get(0).getListingId()).isEqualTo(10L);
    }

    @Test
    void cancelOrderShouldMarkCancelledWhenPending() {
        Order order = newOrder(99L, 7L, OrderStatus.PENDING_PAYMENT);
        when(orderMapper.selectById(99L)).thenReturn(order);

        orderService.cancelOrder(7L, 99L);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED.getCode());
        verify(orderMapper).updateById(order);
    }

    @Test
    void cancelOrderShouldRejectAlreadyPaid() {
        Order order = newOrder(99L, 7L, OrderStatus.PAID);
        when(orderMapper.selectById(99L)).thenReturn(order);

        assertThatThrownBy(() -> orderService.cancelOrder(7L, 99L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("只有待支付订单可以取消");
    }

    @Test
    void cancelOrderShouldRejectForeignOrder() {
        Order order = newOrder(99L, 5L, OrderStatus.PENDING_PAYMENT);
        when(orderMapper.selectById(99L)).thenReturn(order);

        assertThatThrownBy(() -> orderService.cancelOrder(7L, 99L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("订单不存在");
    }

    @Test
    void listMyOrdersShouldGroupItems() {
        Order order1 = newOrder(1L, 7L, OrderStatus.PENDING_PAYMENT);
        Order order2 = newOrder(2L, 7L, OrderStatus.PAID);
        when(orderMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(order1, order2));

        OrderItem item1 = new OrderItem();
        item1.setOrderId(1L);
        item1.setListingId(100L);
        OrderItem item2 = new OrderItem();
        item2.setOrderId(2L);
        item2.setListingId(200L);
        when(orderItemMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(item1, item2));

        List<OrderVO> result = orderService.listMyOrders(7L);
        assertThat(result).hasSize(2);
        assertThat(result.get(0).getItems().get(0).getListingId()).isEqualTo(100L);
        assertThat(result.get(1).getItems().get(0).getListingId()).isEqualTo(200L);
    }

    @Test
    void expirePendingOrdersShouldReturnAffectedCount() {
        when(orderMapper.markPendingExpired()).thenReturn(3);
        assertThat(orderService.expirePendingOrders()).isEqualTo(3);
    }

    private Listing publishedListing(Long id, Long sellerUserId, BigDecimal askPrice) {
        Listing listing = new Listing();
        listing.setId(id);
        listing.setConversationId(id * 10);
        listing.setSellerUserId(sellerUserId);
        listing.setTitle("Listing " + id);
        listing.setAskPrice(askPrice);
        listing.setStatus(ListingStatus.PUBLISHED.getCode());
        return listing;
    }

    private Order newOrder(Long id, Long buyerUserId, OrderStatus status) {
        Order order = new Order();
        order.setId(id);
        order.setBuyerUserId(buyerUserId);
        order.setStatus(status.getCode());
        order.setTotalAmount(new BigDecimal("9.99"));
        order.setCurrency("CNY");
        order.setCreatedAt(LocalDateTime.now());
        return order;
    }
}
