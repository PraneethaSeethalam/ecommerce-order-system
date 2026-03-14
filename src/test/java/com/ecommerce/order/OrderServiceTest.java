package com.ecommerce.order;

import com.ecommerce.order.dto.*;
import com.ecommerce.order.exception.OrderCancellationException;
import com.ecommerce.order.exception.OrderNotFoundException;
import com.ecommerce.order.exception.InvalidOrderStatusException;
import com.ecommerce.order.model.Order;
import com.ecommerce.order.model.OrderStatus;
import com.ecommerce.order.repository.OrderRepository;
import com.ecommerce.order.service.OrderMapper;
import com.ecommerce.order.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("OrderService Unit Tests")
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderMapper orderMapper;

    @InjectMocks
    private OrderService orderService;

    private Order pendingOrder;
    private Order processingOrder;
    private OrderResponse sampleResponse;

    @BeforeEach
    void setUp() {
        pendingOrder = Order.builder()
                .id(1L)
                .customerId("CUST-001")
                .customerName("Alice")
                .customerEmail("alice@test.com")
                .shippingAddress("123 Main St")
                .status(OrderStatus.PENDING)
                .totalAmount(new BigDecimal("99.99"))
                .createdAt(LocalDateTime.now())
                .build();

        processingOrder = Order.builder()
                .id(2L)
                .customerId("CUST-002")
                .customerName("Bob")
                .customerEmail("bob@test.com")
                .shippingAddress("456 Oak Ave")
                .status(OrderStatus.PROCESSING)
                .totalAmount(new BigDecimal("49.99"))
                .createdAt(LocalDateTime.now())
                .build();

        sampleResponse = OrderResponse.builder()
                .id(1L)
                .status(OrderStatus.PENDING)
                .build();
    }

    // ─── Create Order ────────────────────────────────────────────────────────

    @Nested
    @DisplayName("createOrder()")
    class CreateOrderTests {

        @Test
        @DisplayName("should create order and return response")
        void shouldCreateOrderSuccessfully() {
            CreateOrderRequest request = CreateOrderRequest.builder()
                    .customerId("CUST-001")
                    .customerName("Alice")
                    .customerEmail("alice@test.com")
                    .shippingAddress("123 Main St")
                    .items(List.of(new OrderItemRequest("P-1", "Widget", 2, new BigDecimal("25.00"))))
                    .build();

            when(orderRepository.save(any(Order.class))).thenReturn(pendingOrder);
            when(orderMapper.toOrderResponse(pendingOrder)).thenReturn(sampleResponse);

            OrderResponse result = orderService.createOrder(request);

            assertThat(result).isNotNull();
            assertThat(result.getId()).isEqualTo(1L);
            verify(orderRepository, times(1)).save(any(Order.class));
        }
    }

    // ─── Get Order ───────────────────────────────────────────────────────────

    @Nested
    @DisplayName("getOrderById()")
    class GetOrderTests {

        @Test
        @DisplayName("should return order when found")
        void shouldReturnOrderWhenFound() {
            when(orderRepository.findById(1L)).thenReturn(Optional.of(pendingOrder));
            when(orderMapper.toOrderResponse(pendingOrder)).thenReturn(sampleResponse);

            OrderResponse result = orderService.getOrderById(1L);

            assertThat(result).isNotNull();
            verify(orderRepository).findById(1L);
        }

        @Test
        @DisplayName("should throw OrderNotFoundException when order not found")
        void shouldThrowWhenOrderNotFound() {
            when(orderRepository.findById(999L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> orderService.getOrderById(999L))
                    .isInstanceOf(OrderNotFoundException.class)
                    .hasMessageContaining("999");
        }
    }

    // ─── Update Status ───────────────────────────────────────────────────────

    @Nested
    @DisplayName("updateOrderStatus()")
    class UpdateStatusTests {

        @Test
        @DisplayName("should allow PENDING → PROCESSING transition")
        void shouldAllowPendingToProcessing() {
            when(orderRepository.findById(1L)).thenReturn(Optional.of(pendingOrder));
            when(orderRepository.save(any())).thenReturn(pendingOrder);
            when(orderMapper.toOrderResponse(any())).thenReturn(
                    OrderResponse.builder().id(1L).status(OrderStatus.PROCESSING).build());

            UpdateOrderStatusRequest req = new UpdateOrderStatusRequest(OrderStatus.PROCESSING, null);
            OrderResponse result = orderService.updateOrderStatus(1L, req);

            assertThat(result.getStatus()).isEqualTo(OrderStatus.PROCESSING);
        }

        @Test
        @DisplayName("should reject PENDING → DELIVERED (invalid jump)")
        void shouldRejectInvalidTransition() {
            when(orderRepository.findById(1L)).thenReturn(Optional.of(pendingOrder));

            UpdateOrderStatusRequest req = new UpdateOrderStatusRequest(OrderStatus.DELIVERED, null);

            assertThatThrownBy(() -> orderService.updateOrderStatus(1L, req))
                    .isInstanceOf(InvalidOrderStatusException.class);
        }

        @Test
        @DisplayName("should reject any transition from a terminal DELIVERED status")
        void shouldRejectTransitionFromDelivered() {
            Order deliveredOrder = Order.builder()
                    .id(3L).status(OrderStatus.DELIVERED)
                    .customerName("Dave").customerId("C3")
                    .customerEmail("d@test.com").shippingAddress("addr")
                    .totalAmount(BigDecimal.TEN).build();

            when(orderRepository.findById(3L)).thenReturn(Optional.of(deliveredOrder));

            UpdateOrderStatusRequest req = new UpdateOrderStatusRequest(OrderStatus.SHIPPED, null);
            assertThatThrownBy(() -> orderService.updateOrderStatus(3L, req))
                    .isInstanceOf(InvalidOrderStatusException.class);
        }
    }

    // ─── Cancel Order ────────────────────────────────────────────────────────

    @Nested
    @DisplayName("cancelOrder()")
    class CancelOrderTests {

        @Test
        @DisplayName("should cancel a PENDING order")
        void shouldCancelPendingOrder() {
            when(orderRepository.findById(1L)).thenReturn(Optional.of(pendingOrder));
            when(orderRepository.save(any())).thenReturn(pendingOrder);
            when(orderMapper.toOrderResponse(any())).thenReturn(
                    OrderResponse.builder().id(1L).status(OrderStatus.CANCELLED).build());

            OrderResponse result = orderService.cancelOrder(1L);

            assertThat(result.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        }

        @Test
        @DisplayName("should throw OrderCancellationException for non-PENDING order")
        void shouldThrowForNonPendingOrder() {
            when(orderRepository.findById(2L)).thenReturn(Optional.of(processingOrder));

            assertThatThrownBy(() -> orderService.cancelOrder(2L))
                    .isInstanceOf(OrderCancellationException.class)
                    .hasMessageContaining("PROCESSING");
        }
    }

    // ─── Scheduler ───────────────────────────────────────────────────────────

    @Nested
    @DisplayName("promoteAllPendingToProcessing()")
    class SchedulerTests {

        @Test
        @DisplayName("should bulk-update PENDING orders and return count")
        void shouldPromotePendingOrders() {
            when(orderRepository.countByStatus(OrderStatus.PENDING)).thenReturn(3L);
            when(orderRepository.bulkUpdateStatus(
                    eq(OrderStatus.PENDING), eq(OrderStatus.PROCESSING), any()))
                    .thenReturn(3);

            int count = orderService.promoteAllPendingToProcessing();

            assertThat(count).isEqualTo(3);
            verify(orderRepository).bulkUpdateStatus(
                    eq(OrderStatus.PENDING), eq(OrderStatus.PROCESSING), any());
        }

        @Test
        @DisplayName("should return 0 when there are no PENDING orders")
        void shouldReturnZeroWhenNoPendingOrders() {
            when(orderRepository.countByStatus(OrderStatus.PENDING)).thenReturn(0L);

            int count = orderService.promoteAllPendingToProcessing();

            assertThat(count).isZero();
            verify(orderRepository, never()).bulkUpdateStatus(any(), any(), any());
        }
    }
}
