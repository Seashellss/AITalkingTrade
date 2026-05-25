package com.aidata.service.impl;

import com.aidata.entity.OrderItem;
import com.aidata.entity.User;
import com.aidata.entity.WalletTransaction;
import com.aidata.mapper.OrderItemMapper;
import com.aidata.mapper.OrderMapper;
import com.aidata.mapper.UserMapper;
import com.aidata.mapper.WalletTransactionMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WalletServiceImplTest {

    @Mock
    private OrderMapper orderMapper;

    @Mock
    private OrderItemMapper orderItemMapper;

    @Mock
    private UserMapper userMapper;

    @Mock
    private WalletTransactionMapper walletTransactionMapper;

    @InjectMocks
    private WalletServiceImpl walletService;

    @Test
    void shouldCreditSellerAndRecordPlatformFeeOnFirstSuccess() {
        when(orderMapper.markPaid(any(Long.class), any(String.class), any(String.class), any(LocalDateTime.class))).thenReturn(1);

        OrderItem item = orderItem(10L, 99L, "30.00", "27.00", "3.00");
        when(orderItemMapper.selectByOrderId(1L)).thenReturn(List.of(item));

        User seller = seller(99L, "5.00", "20.00", 2);
        when(userMapper.selectById(99L)).thenReturn(seller);

        boolean changed = walletService.onOrderPaid(1L, "mock", "MOCK-ABC", LocalDateTime.now());

        assertThat(changed).isTrue();
        assertThat(seller.getWalletBalance()).isEqualByComparingTo("32.00");
        assertThat(seller.getTotalIncome()).isEqualByComparingTo("47.00");
        assertThat(seller.getTotalSales()).isEqualTo(3);
        verify(userMapper).updateById(seller);

        ArgumentCaptor<WalletTransaction> txCaptor = ArgumentCaptor.forClass(WalletTransaction.class);
        verify(walletTransactionMapper, org.mockito.Mockito.times(2)).insert(txCaptor.capture());

        List<WalletTransaction> persisted = txCaptor.getAllValues();
        WalletTransaction saleTx = persisted.get(0);
        assertThat(saleTx.getType()).isEqualTo(1);
        assertThat(saleTx.getUserId()).isEqualTo(99L);
        assertThat(saleTx.getAmount()).isEqualByComparingTo("27.00");
        assertThat(saleTx.getBalanceAfter()).isEqualByComparingTo("32.00");

        WalletTransaction feeTx = persisted.get(1);
        assertThat(feeTx.getType()).isEqualTo(2);
        assertThat(feeTx.getUserId()).isEqualTo(0L);
        assertThat(feeTx.getAmount()).isEqualByComparingTo("3.00");
    }

    @Test
    void shouldShortCircuitWhenOrderAlreadyPaid() {
        when(orderMapper.markPaid(any(Long.class), any(String.class), any(String.class), any(LocalDateTime.class))).thenReturn(0);

        boolean changed = walletService.onOrderPaid(1L, "mock", "MOCK-ABC", LocalDateTime.now());

        assertThat(changed).isFalse();
        verify(orderItemMapper, never()).selectByOrderId(any());
        verify(userMapper, never()).selectById(any());
        verify(walletTransactionMapper, never()).insert(any());
    }

    @Test
    void shouldSkipCreditWhenSellerMissingButStillRecordPlatformFee() {
        when(orderMapper.markPaid(any(Long.class), any(String.class), any(String.class), any(LocalDateTime.class))).thenReturn(1);
        OrderItem item = orderItem(10L, 99L, "30.00", "27.00", "3.00");
        when(orderItemMapper.selectByOrderId(1L)).thenReturn(List.of(item));
        when(userMapper.selectById(99L)).thenReturn(null);

        walletService.onOrderPaid(1L, "mock", "MOCK-ABC", LocalDateTime.now());

        verify(userMapper, never()).updateById(any());
        ArgumentCaptor<WalletTransaction> txCaptor = ArgumentCaptor.forClass(WalletTransaction.class);
        verify(walletTransactionMapper).insert(txCaptor.capture());
        assertThat(txCaptor.getValue().getType()).isEqualTo(2);
    }

    @Test
    void shouldHandleZeroAmountItemGracefully() {
        when(orderMapper.markPaid(any(Long.class), any(String.class), any(String.class), any(LocalDateTime.class))).thenReturn(1);
        OrderItem item = orderItem(10L, 99L, "0.00", "0.00", "0.00");
        when(orderItemMapper.selectByOrderId(1L)).thenReturn(List.of(item));

        boolean changed = walletService.onOrderPaid(1L, "mock", "MOCK-ABC", LocalDateTime.now());

        assertThat(changed).isTrue();
        verify(userMapper, never()).selectById(any());
        verify(walletTransactionMapper, never()).insert(any());
    }

    private OrderItem orderItem(Long listingId, Long sellerUserId, String unit, String seller, String fee) {
        OrderItem item = new OrderItem();
        item.setOrderId(1L);
        item.setListingId(listingId);
        item.setSellerUserId(sellerUserId);
        item.setUnitPrice(new BigDecimal(unit));
        item.setSellerAmount(new BigDecimal(seller));
        item.setPlatformFee(new BigDecimal(fee));
        return item;
    }

    private User seller(Long id, String wallet, String income, int sales) {
        User user = new User();
        user.setId(id);
        user.setWalletBalance(new BigDecimal(wallet));
        user.setTotalIncome(new BigDecimal(income));
        user.setTotalSales(sales);
        return user;
    }
}
