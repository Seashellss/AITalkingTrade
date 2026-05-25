package com.aidata.service.impl;

import com.aidata.entity.OrderItem;
import com.aidata.entity.User;
import com.aidata.entity.WalletTransaction;
import com.aidata.mapper.OrderItemMapper;
import com.aidata.mapper.OrderMapper;
import com.aidata.mapper.UserMapper;
import com.aidata.mapper.WalletTransactionMapper;
import com.aidata.service.WalletService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
public class WalletServiceImpl implements WalletService {

    private static final Long PLATFORM_ACCOUNT_USER_ID = 0L;
    private static final int TYPE_SALE_INCOME = 1;
    private static final int TYPE_PLATFORM_FEE = 2;

    @Autowired
    private OrderMapper orderMapper;

    @Autowired
    private OrderItemMapper orderItemMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private WalletTransactionMapper walletTransactionMapper;

    @Override
    @Transactional
    public boolean onOrderPaid(Long orderId, String provider, String paymentNo, LocalDateTime paidAt) {
        int affected = orderMapper.markPaid(orderId, provider, paymentNo, paidAt);
        if (affected == 0) {
            log.info("Order already paid or missing, skip wallet credit. orderId={}, paymentNo={}", orderId, paymentNo);
            return false;
        }

        List<OrderItem> items = orderItemMapper.selectByOrderId(orderId);
        for (OrderItem item : items) {
            creditSeller(item, orderId);
            recordPlatformFee(item, orderId);
        }
        log.info(
                "Order paid. orderId={}, paymentNo={}, itemCount={}, provider={}",
                orderId,
                paymentNo,
                items.size(),
                provider
        );
        return true;
    }

    private void creditSeller(OrderItem item, Long orderId) {
        if (item.getSellerAmount() == null || item.getSellerAmount().signum() == 0) {
            return;
        }
        User seller = userMapper.selectById(item.getSellerUserId());
        if (seller == null) {
            log.warn("Seller not found while crediting. sellerUserId={}, orderId={}", item.getSellerUserId(), orderId);
            return;
        }

        BigDecimal newBalance = nullToZero(seller.getWalletBalance()).add(item.getSellerAmount());
        BigDecimal newIncome = nullToZero(seller.getTotalIncome()).add(item.getSellerAmount());
        seller.setWalletBalance(newBalance);
        seller.setTotalIncome(newIncome);
        seller.setTotalSales((seller.getTotalSales() == null ? 0 : seller.getTotalSales()) + 1);
        userMapper.updateById(seller);

        WalletTransaction tx = new WalletTransaction();
        tx.setUserId(item.getSellerUserId());
        tx.setType(TYPE_SALE_INCOME);
        tx.setAmount(item.getSellerAmount());
        tx.setBalanceAfter(newBalance);
        tx.setRelatedOrderId(orderId);
        tx.setRelatedListingId(item.getListingId());
        tx.setMemo("Sale income for listing " + item.getListingId());
        walletTransactionMapper.insert(tx);
    }

    private void recordPlatformFee(OrderItem item, Long orderId) {
        if (item.getPlatformFee() == null || item.getPlatformFee().signum() == 0) {
            return;
        }
        WalletTransaction tx = new WalletTransaction();
        tx.setUserId(PLATFORM_ACCOUNT_USER_ID);
        tx.setType(TYPE_PLATFORM_FEE);
        tx.setAmount(item.getPlatformFee());
        tx.setBalanceAfter(BigDecimal.ZERO);
        tx.setRelatedOrderId(orderId);
        tx.setRelatedListingId(item.getListingId());
        tx.setMemo("Platform fee for listing " + item.getListingId());
        walletTransactionMapper.insert(tx);
    }

    private BigDecimal nullToZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
