package com.ecommerce.order.config;

import com.ecommerce.order.dto.CreateOrderRequest;
import com.ecommerce.order.dto.OrderItemRequest;
import com.ecommerce.order.dto.UpdateOrderStatusRequest;
import com.ecommerce.order.model.OrderStatus;
import com.ecommerce.order.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/**
 * The database with sample orders so the API is immediately usable
 * via Swagger UI
 *
 * Only runs on the default profile (not during tests).
 */
@Component
@RequiredArgsConstructor
@Slf4j
@Profile("!test")
public class DataLoader implements CommandLineRunner {

    private final OrderService orderService;

    @Override
    public void run(String... args) {
        log.info("---sample orders ---");

        // Order 1: stays PENDING (will be picked up by scheduler)
        var order1 = orderService.createOrder(CreateOrderRequest.builder()
                .customerId("CUST-001")
                .customerName("Suresh")
                .customerEmail("suresh@example.com")
                .shippingAddress("123 Main St, Hyderabad")
                .comments("Please leave at the door")
                .items(List.of(
                        new OrderItemRequest("PROD-101", "Wireless Headphones", 1, new BigDecimal("89.99")),
                        new OrderItemRequest("PROD-102", "Phone Case", 2, new BigDecimal("12.50"))
                ))
                .build());
        log.info("Order #{} — PENDING", order1.getId());

        // Order 2: advanced to PROCESSING
        var order2 = orderService.createOrder(CreateOrderRequest.builder()
                .customerId("CUST-002")
                .customerName("Ramesh")
                .customerEmail("Ramesh@example.com")
                .shippingAddress("456 st,Kerala")
                .items(List.of(
                        new OrderItemRequest("PROD-201", "Laptop Stand", 1, new BigDecimal("45.00")),
                        new OrderItemRequest("PROD-202", "USB-C Hub", 1, new BigDecimal("35.99"))
                ))
                .build());
        orderService.updateOrderStatus(order2.getId(),
                new UpdateOrderStatusRequest(OrderStatus.PROCESSING, "Picked from warehouse"));
        log.info("Order #{} — PROCESSING", order2.getId());

        // Order 3: advanced to SHIPPED
        var order3 = orderService.createOrder(CreateOrderRequest.builder()
                .customerId("CUST-003")
                .customerName("Rajesh")
                .customerEmail("Rajesh@example.com")
                .shippingAddress("789 st,bang")
                .items(List.of(
                        new OrderItemRequest("PROD-301", "Mechanical Keyboard", 1, new BigDecimal("129.99"))
                ))
                .build());
        orderService.updateOrderStatus(order3.getId(),
                new UpdateOrderStatusRequest(OrderStatus.PROCESSING, null));
        orderService.updateOrderStatus(order3.getId(),
                new UpdateOrderStatusRequest(OrderStatus.SHIPPED, "Shipped via FedEx — tracking: FX123456"));
        log.info("Order #{} — SHIPPED", order3.getId());

        // Order 4: fully DELIVERED
        var order4 = orderService.createOrder(CreateOrderRequest.builder()
                .customerId("CUST-001")
                .customerName("kamesh")
                .customerEmail("kamesh@example.com")
                .shippingAddress("123 Main St, gujarat")
                .items(List.of(
                        new OrderItemRequest("PROD-401", "Smart Watch", 1, new BigDecimal("249.99")),
                        new OrderItemRequest("PROD-402", "Watch Charger", 1, new BigDecimal("19.99"))
                ))
                .build());
        orderService.updateOrderStatus(order4.getId(), new UpdateOrderStatusRequest(OrderStatus.PROCESSING, null));
        orderService.updateOrderStatus(order4.getId(), new UpdateOrderStatusRequest(OrderStatus.SHIPPED, null));
        orderService.updateOrderStatus(order4.getId(), new UpdateOrderStatusRequest(OrderStatus.DELIVERED, "Delivered successfully"));
        log.info("Order #{} — DELIVERED", order4.getId());

        // Order 5: CANCELLED
        var order5 = orderService.createOrder(CreateOrderRequest.builder()
                .customerId("CUST-004")
                .customerName("Raja")
                .customerEmail("raja@example.com")
                .shippingAddress("321 st,AP")
                .items(List.of(
                        new OrderItemRequest("PROD-501", "Gaming Mouse", 1, new BigDecimal("59.99"))
                ))
                .build());
        orderService.cancelOrder(order5.getId());
        log.info("Order #{} — CANCELLED", order5.getId());

        log.info("--- Sample data complete: 5 orders created ---");
    }
}
