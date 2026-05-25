package com.aidata.scheduler;

import com.aidata.service.OrderService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class OrderExpirationScheduler {

    @Autowired
    private OrderService orderService;

    @Scheduled(fixedDelayString = "${trade.expire-scan-interval-ms:60000}", initialDelay = 60000)
    public void scanExpired() {
        try {
            orderService.expirePendingOrders();
        } catch (Exception e) {
            log.error("Failed to expire pending orders.", e);
        }
    }
}
