package com.ecommerce.order.controller;

import com.ecommerce.order.dto.*;
import com.ecommerce.order.model.OrderStatus;
import com.ecommerce.order.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Orders", description = "E-Commerce Order Processing API")
public class OrderController {

    private final OrderService orderService;

    // ─── POST /api/v1/orders ─────────────────────────────────────────────────

    @PostMapping("/create")
    @Operation(summary = "Place a new order",
               description = "Creates a new order in PENDING status with one or more items.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201",
            description = "Order created successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
            description = "Invalid request payload")
    })
    public ResponseEntity<ApiResponse<OrderResponse>> createOrder(
            @Valid @RequestBody CreateOrderRequest request) {

        log.info("POST /orders - customer: {}", request.getCustomerId());
        OrderResponse order = orderService.createOrder(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(order, "Order placed successfully"));
    }

    // ─── GET /api/v1/orders/{id} ──────────────────────────────────────────────

    @GetMapping("get/{orderId}")
    @Operation(summary = "Get order by ID",
               description = "Retrieves full order details including all line items.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
            description = "Order found"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
            description = "Order not found")
    })
    public ResponseEntity<ApiResponse<OrderResponse>> getOrder(
            @Parameter(description = "Order ID") @PathVariable Long orderId) {

        log.info("GET /orders/{}", orderId);
        OrderResponse order = orderService.getOrderById(orderId);
        return ResponseEntity.ok(ApiResponse.success(order, "Order retrieved successfully"));
    }

    // ─── GET /api/v1/orders ───────────────────────────────────────────────────

    @GetMapping("/getall")
    @Operation(summary = "List all orders",
               description = "Returns all orders. Optionally filter by status query param.")
    public ResponseEntity<ApiResponse<List<OrderSummaryResponse>>> getAllOrders(
            @Parameter(description = "Filter by order status (optional)")
            @RequestParam(required = false) OrderStatus status) {

        log.info("GET /orders - status filter: {}", status);
        List<OrderSummaryResponse> orders = orderService.getAllOrders(status);
        String message = orders.isEmpty()
                ? "No orders found"
                : orders.size() + " order(s) retrieved";
        return ResponseEntity.ok(ApiResponse.success(orders, message));
    }

    // ─── PATCH /api/v1/orders/{id}/status ────────────────────────────────────

    @PatchMapping("/{orderId}/status")
    @Operation(summary = "Update order status",
               description = "Transitions an order to the next valid status. " +
                             "Valid flow: PENDING → PROCESSING → SHIPPED → DELIVERED.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
            description = "Status updated"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
            description = "Invalid status transition"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
            description = "Order not found")
    })
    public ResponseEntity<ApiResponse<OrderResponse>> updateOrderStatus(
            @Parameter(description = "Order ID") @PathVariable Long orderId,
            @Valid @RequestBody UpdateOrderStatusRequest request) {

        log.info("PATCH /orders/{}/status → {}", orderId, request.getStatus());
        OrderResponse order = orderService.updateOrderStatus(orderId, request);
        return ResponseEntity.ok(ApiResponse.success(order,
                "Order status updated to " + order.getStatus()));
    }

    // ─── DELETE /api/v1/orders/{id} ───────────────────────────────────────────

    @DeleteMapping("/{orderId}")
    @Operation(summary = "Cancel an order",
               description = "Cancels an order. Only orders in PENDING status can be cancelled.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
            description = "Order cancelled"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
            description = "Order not found"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
            description = "Order cannot be cancelled — not in PENDING status")
    })
    public ResponseEntity<ApiResponse<OrderResponse>> cancelOrder(
            @Parameter(description = "Order ID") @PathVariable Long orderId) {

        log.info("DELETE /orders/{} (cancel)", orderId);
        OrderResponse order = orderService.cancelOrder(orderId);
        return ResponseEntity.ok(ApiResponse.success(order, "Order cancelled successfully"));
    }
}
