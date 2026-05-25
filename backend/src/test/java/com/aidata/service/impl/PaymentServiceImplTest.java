package com.aidata.service.impl;

import com.aidata.config.PaymentProperties;
import com.aidata.entity.Order;
import com.aidata.enums.OrderStatus;
import com.aidata.exception.BusinessException;
import com.aidata.mapper.OrderMapper;
import com.aidata.payment.CallbackContext;
import com.aidata.payment.CallbackResult;
import com.aidata.payment.PaymentProvider;
import com.aidata.payment.PaymentProviderRegistry;
import com.aidata.payment.PaymentSignatureException;
import com.aidata.payment.PaymentStatus;
import com.aidata.payment.PrepayResult;
import com.aidata.service.WalletService;
import com.aidata.vo.PayResultVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceImplTest {

    @Mock
    private OrderMapper orderMapper;

    @Mock
    private PaymentProviderRegistry providerRegistry;

    @Mock
    private WalletService walletService;

    @Mock
    private PaymentProvider provider;

    private PaymentServiceImpl paymentService;

    @BeforeEach
    void setUp() {
        paymentService = new PaymentServiceImpl();
        ReflectionTestUtils.setField(paymentService, "orderMapper", orderMapper);
        ReflectionTestUtils.setField(paymentService, "providerRegistry", providerRegistry);
        ReflectionTestUtils.setField(paymentService, "paymentProperties", new PaymentProperties());
        ReflectionTestUtils.setField(paymentService, "walletService", walletService);

        lenient().when(provider.name()).thenReturn("mock");
    }

    @Test
    void payShouldThrowWhenOrderNotFound() {
        when(orderMapper.selectById(99L)).thenReturn(null);
        assertThatThrownBy(() -> paymentService.pay(7L, 99L, "mock", "127.0.0.1"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("订单不存在");
    }

    @Test
    void payShouldThrowWhenBuyerMismatched() {
        Order order = pendingOrder(5L);
        when(orderMapper.selectById(99L)).thenReturn(order);
        assertThatThrownBy(() -> paymentService.pay(7L, 99L, "mock", "127.0.0.1"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("订单不存在");
    }

    @Test
    void payShouldThrowWhenOrderAlreadyPaid() {
        Order order = pendingOrder(7L);
        order.setStatus(OrderStatus.PAID.getCode());
        when(orderMapper.selectById(99L)).thenReturn(order);
        assertThatThrownBy(() -> paymentService.pay(7L, 99L, "mock", "127.0.0.1"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("订单不在待支付状态");
    }

    @Test
    void payShouldRejectRepeatedInitiation() {
        Order order = pendingOrder(7L);
        order.setPaymentNo("MOCK-OLD");
        when(orderMapper.selectById(99L)).thenReturn(order);
        assertThatThrownBy(() -> paymentService.pay(7L, 99L, "mock", "127.0.0.1"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("订单已发起支付");
    }

    @Test
    void payShouldDispatchWalletWhenProviderReportsAlreadyPaid() {
        Order order = pendingOrder(7L);
        when(orderMapper.selectById(99L)).thenReturn(order);
        when(providerRegistry.get("mock")).thenReturn(provider);
        when(provider.createPrepay(any())).thenReturn(PrepayResult.mockPaid("MOCK-NEW"));
        when(walletService.onOrderPaid(eq(99L), eq("mock"), eq("MOCK-NEW"), any(LocalDateTime.class))).thenReturn(true);

        PayResultVO result = paymentService.pay(7L, 99L, "mock", "127.0.0.1");

        assertThat(result.isAlreadyPaid()).isTrue();
        assertThat(result.getOrderStatus()).isEqualTo(OrderStatus.PAID.getCode());
        assertThat(result.getPaymentNo()).isEqualTo("MOCK-NEW");
        verify(walletService).onOrderPaid(eq(99L), eq("mock"), eq("MOCK-NEW"), any(LocalDateTime.class));
        verify(orderMapper, never()).attachPaymentNo(any(), any(), any());
    }

    @Test
    void payShouldStorePaymentNoWhenPrepayPending() {
        Order order = pendingOrder(7L);
        when(orderMapper.selectById(99L)).thenReturn(order);
        when(providerRegistry.get("wechat")).thenReturn(provider);
        lenient().when(provider.name()).thenReturn("wechat");
        when(provider.createPrepay(any())).thenReturn(
                new PrepayResult("wechat", "WX-1", "https://pay/qr", null, null, false, null)
        );
        when(orderMapper.attachPaymentNo(99L, "wechat", "WX-1")).thenReturn(1);

        PayResultVO result = paymentService.pay(7L, 99L, "wechat", "127.0.0.1");

        assertThat(result.isAlreadyPaid()).isFalse();
        assertThat(result.getOrderStatus()).isEqualTo(OrderStatus.PENDING_PAYMENT.getCode());
        assertThat(result.getPayUrl()).isEqualTo("https://pay/qr");
        verify(walletService, never()).onOrderPaid(any(), any(), any(), any());
    }

    @Test
    void payShouldFailWhenAttachConflicts() {
        Order order = pendingOrder(7L);
        when(orderMapper.selectById(99L)).thenReturn(order);
        when(providerRegistry.get("wechat")).thenReturn(provider);
        lenient().when(provider.name()).thenReturn("wechat");
        when(provider.createPrepay(any())).thenReturn(
                new PrepayResult("wechat", "WX-1", "https://pay/qr", null, null, false, null)
        );
        when(orderMapper.attachPaymentNo(99L, "wechat", "WX-1")).thenReturn(0);

        assertThatThrownBy(() -> paymentService.pay(7L, 99L, "wechat", "127.0.0.1"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("订单状态已变更，无法继续支付");
    }

    @Test
    void handleCallbackShouldInvokeWalletOnSuccess() {
        when(providerRegistry.get("mock")).thenReturn(provider);
        CallbackResult callback = new CallbackResult("mock", "MOCK-1", PaymentStatus.SUCCESS, LocalDateTime.now(), "{}");
        when(provider.verifyAndParseCallback(any())).thenReturn(callback);

        Order order = pendingOrder(7L);
        order.setId(42L);
        when(orderMapper.selectByPaymentNo("MOCK-1")).thenReturn(order);

        paymentService.handleCallback("mock", new CallbackContext(null, "{}".getBytes(), "application/json"));

        verify(walletService).onOrderPaid(eq(42L), eq("mock"), eq("MOCK-1"), any(LocalDateTime.class));
    }

    @Test
    void handleCallbackShouldIgnoreUnknownPaymentNo() {
        when(providerRegistry.get("mock")).thenReturn(provider);
        when(provider.verifyAndParseCallback(any())).thenReturn(
                new CallbackResult("mock", "GHOST", PaymentStatus.SUCCESS, LocalDateTime.now(), "{}")
        );
        when(orderMapper.selectByPaymentNo("GHOST")).thenReturn(null);

        paymentService.handleCallback("mock", new CallbackContext(null, "{}".getBytes(), "application/json"));

        verify(walletService, never()).onOrderPaid(any(), any(), any(), any());
    }

    @Test
    void handleCallbackShouldPropagateSignatureFailure() {
        when(providerRegistry.get("mock")).thenReturn(provider);
        when(provider.verifyAndParseCallback(any())).thenThrow(new PaymentSignatureException("bad sig"));

        assertThatThrownBy(() ->
                paymentService.handleCallback("mock", new CallbackContext(null, new byte[0], "application/json"))
        ).isInstanceOf(PaymentSignatureException.class);
    }

    @Test
    void handleCallbackShouldMarkFailedWhenProviderReportsFailed() {
        when(providerRegistry.get("mock")).thenReturn(provider);
        when(provider.verifyAndParseCallback(any())).thenReturn(
                new CallbackResult("mock", "MOCK-1", PaymentStatus.FAILED, null, "{}")
        );
        Order order = pendingOrder(7L);
        order.setId(42L);
        when(orderMapper.selectByPaymentNo("MOCK-1")).thenReturn(order);

        paymentService.handleCallback("mock", new CallbackContext(null, "{}".getBytes(), "application/json"));

        assertThat(order.getStatus()).isEqualTo(OrderStatus.PAYMENT_FAILED.getCode());
        verify(orderMapper).updateById(order);
        verify(walletService, never()).onOrderPaid(any(), any(), any(), any());
    }

    private Order pendingOrder(Long buyerUserId) {
        Order order = new Order();
        order.setId(99L);
        order.setBuyerUserId(buyerUserId);
        order.setStatus(OrderStatus.PENDING_PAYMENT.getCode());
        order.setTotalAmount(new BigDecimal("9.99"));
        order.setCurrency("CNY");
        order.setExpiresAt(LocalDateTime.now().plusMinutes(30));
        return order;
    }
}
