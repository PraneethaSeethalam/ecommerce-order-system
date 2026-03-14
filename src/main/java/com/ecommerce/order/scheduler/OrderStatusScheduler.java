package com.ecommerce.order.scheduler;

import com.ecommerce.order.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Background job that automatically promotes PENDING orders to PROCESSING.
 *
 * Runs every 5 minutes as configured in application.properties:
 *   order.scheduler.pending-to-processing.cron=0 * /5 * * * *
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class OrderStatusScheduler {

    private final OrderService orderService;

    /**
     * Every 5 minutes: find all PENDING orders and flip them to PROCESSING.
     */
    @Scheduled(cron = "${order.scheduler.pending-to-processing.cron}")
    public void promotePendingOrdersToProcessing() {
        log.info("=== Scheduler triggered: promoting PENDING → PROCESSING ===");
        try {
            int count = orderService.promoteAllPendingToProcessing();
            if (count > 0) {
                log.info("Scheduler completed: {} order(s) promoted to PROCESSING", count);
            } else {
                log.info("Scheduler completed: no PENDING orders found");
            }
        } catch (Exception ex) {
            log.error("Scheduler failed while promoting orders: {}", ex.getMessage(), ex);
        }
    }
}
