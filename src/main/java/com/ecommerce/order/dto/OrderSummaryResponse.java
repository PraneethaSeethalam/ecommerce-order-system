package com.ecommerce.order.dto;

import com.ecommerce.order.model.OrderStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderSummaryResponse {
    private Long id;
    private String customerId;
    private String customerName;
    private OrderStatus status;
    private BigDecimal totalAmount;
    private int itemCount;
    private LocalDateTime createdAt;
}
