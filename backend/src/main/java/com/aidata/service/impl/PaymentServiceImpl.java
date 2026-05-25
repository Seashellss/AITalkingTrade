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
import com.aidata.payment.PaymentStatus;
import com.aidata.payment.PrepayRequest;
import com.aidata.payment.PrepayResult;
import com.aidata.service.PaymentService;
import com.aidata.service.WalletService;
import com.aidata.vo.PayResultVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Objects;

@Slf4j
@Service
public class PaymentServiceImpl implements PaymentService {

    @Autowired
    private OrderMapper orderMapper;

    @Autowired
    private PaymentProviderRegistry providerRegistry;

    @Autowired
    private PaymentProperties paymentProperties;

    @Autowired
    private WalletService walletService;

    @Override
    @Transactional
    public PayResultVO pay(Long buyerUserId, Long orderId, String providerName, String clientIp) {
        Order order = orderMapper.selectById(orderId);
        if (order == null || !Objects.equals(order.getBuyerUserId(), buyerUserId)) {
            throw new BusinessException("订单不存在");
        }
        if (!OrderStatus.PENDING_PAYMENT.getCode().equals(order.getStatus())) {
            throw new BusinessException("订单不在待支付状态");
        }
        if (StringUtils.hasText(order.getPaymentNo())) {
            throw new BusinessException("订单已发起支付，请完成支付或等待订单过期");
        }

        PaymentProvider provider = providerRegistry.get(providerName);
        PrepayRequest request = new PrepayRequest(
                order.getId(),
                order.getTotalAmount(),
                order.getCurrency(),
                "AI Data Trade Order #" + order.getId(),
                buyerUserId,
                order.getExpiresAt(),
                resolveNotifyUrl(provider.name()),
                clientIp
        );

        PrepayResult prepay = provider.createPrepay(request);
        if (prepay == null || !StringUtils.hasText(prepay.paymentNo())) {
            throw new BusinessException("支付下单失败：未返回支付单号");
        }

        boolean handledAsPaid = false;
        if (prepay.alreadyPaid()) {
            handledAsPaid = walletService.onOrderPaid(
                    order.getId(),
                    provider.name(),
                    prepay.paymentNo(),
                    LocalDateTime.now()
            );
        } else {
            int affected = orderMapper.attachPaymentNo(order.getId(), provider.name(), prepay.paymentNo());
            if (affected == 0) {
                throw new BusinessException("订单状态已变更，无法继续支付");
            }
        }

        log.info(
                "Payment initiated. orderId={}, provider={}, paymentNo={}, alreadyPaid={}",
                order.getId(),
                provider.name(),
                prepay.paymentNo(),
                prepay.alreadyPaid()
        );

        return buildResult(order.getId(), provider.name(), prepay, handledAsPaid || prepay.alreadyPaid());
    }

    @Override
    public void handleCallback(String providerName, CallbackContext context) {
        PaymentProvider provider = providerRegistry.get(providerName);
        CallbackResult callback = provider.verifyAndParseCallback(context);

        Order order = orderMapper.selectByPaymentNo(callback.paymentNo());
        if (order == null) {
            log.warn("Callback paymentNo not found, ignoring. provider={}, paymentNo={}", providerName, callback.paymentNo());
            return;
        }

        if (callback.status() == PaymentStatus.SUCCESS) {
            walletService.onOrderPaid(
                    order.getId(),
                    provider.name(),
                    callback.paymentNo(),
                    callback.paidAt() != null ? callback.paidAt() : LocalDateTime.now()
            );
            return;
        }

        if (callback.status() == PaymentStatus.FAILED
                && OrderStatus.PENDING_PAYMENT.getCode().equals(order.getStatus())) {
            order.setStatus(OrderStatus.PAYMENT_FAILED.getCode());
            orderMapper.updateById(order);
            log.info("Order marked payment_failed via callback. orderId={}, paymentNo={}", order.getId(), callback.paymentNo());
        }
    }

    private String resolveNotifyUrl(String providerName) {
        String base = paymentProperties.getNotifyBaseUrl();
        if (!StringUtils.hasText(base)) {
            return "";
        }
        String trimmed = base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
        return trimmed + "/api/payment/callback/" + providerName;
    }

    private PayResultVO buildResult(Long orderId, String providerName, PrepayResult prepay, boolean paidNow) {
        PayResultVO vo = new PayResultVO();
        vo.setOrderId(orderId);
        vo.setProvider(providerName);
        vo.setPaymentNo(prepay.paymentNo());
        vo.setPayUrl(prepay.payUrl());
        vo.setQrCodeData(prepay.qrCodeData());
        vo.setClientSecret(prepay.clientSecret());
        vo.setAlreadyPaid(paidNow);
        vo.setOrderStatus(paidNow ? OrderStatus.PAID.getCode() : OrderStatus.PENDING_PAYMENT.getCode());
        vo.setOrderStatusDesc(paidNow ? OrderStatus.PAID.getDesc() : OrderStatus.PENDING_PAYMENT.getDesc());
        return vo;
    }
}
