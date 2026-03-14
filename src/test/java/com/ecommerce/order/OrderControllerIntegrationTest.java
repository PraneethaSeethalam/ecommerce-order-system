package com.ecommerce.order;

import com.ecommerce.order.dto.CreateOrderRequest;
import com.ecommerce.order.dto.OrderItemRequest;
import com.ecommerce.order.dto.UpdateOrderStatusRequest;
import com.ecommerce.order.exception.OrderException;
import com.ecommerce.order.model.OrderStatus;
import com.ecommerce.order.scheduler.OrderStatusScheduler;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@DisplayName("Order API Integration Tests")
class OrderControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private OrderStatusScheduler orderStatusScheduler;

    private static final String BASE_URL = "/api/v1/orders";

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private CreateOrderRequest buildRequest(String customerId) {
        return CreateOrderRequest.builder()
                .customerId(customerId)
                .customerName("Test Customer")
                .customerEmail("test@example.com")
                .shippingAddress("789 Test Blvd")
                .items(List.of(new OrderItemRequest("P-001", "Test Product", 2, new BigDecimal("29.99"))))
                .build();
    }

    private long createOrderAndGetId(String customerId) throws Exception {
        String response = mockMvc.perform(post(BASE_URL+"/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(buildRequest(customerId))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        return objectMapper.readTree(response).get("data").get("id").asLong();
    }

    // ─── POST /orders ─────────────────────────────────────────────────────────

    @Test
    @DisplayName("POST /orders → 201 with order in PENDING status")
    void createOrder_ShouldReturn201() throws Exception {
        mockMvc.perform(post(BASE_URL+"/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(buildRequest("CUST-100"))))
                .andDo(print())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andExpect(jsonPath("$.data.customerId").value("CUST-100"))
                .andExpect(jsonPath("$.data.items", hasSize(1)));
    }

    @Test
    @DisplayName("POST /orders → 400 when items list is empty")
    void createOrder_ShouldReturn400_WhenNoItems() throws Exception {
        CreateOrderRequest bad = CreateOrderRequest.builder()
                .customerId("C1").customerName("X").customerEmail("x@x.com")
                .shippingAddress("addr").items(List.of())
                .build();

        mockMvc.perform(post(BASE_URL+"/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bad)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /orders → 400 when email is invalid")
    void createOrder_ShouldReturn400_WhenEmailInvalid() throws Exception {
        CreateOrderRequest bad = CreateOrderRequest.builder()
                .customerId("C1").customerName("Test").customerEmail("NOT_AN_EMAIL")
                .shippingAddress("addr")
                .items(List.of(new OrderItemRequest("P1", "Item", 1, BigDecimal.TEN)))
                .build();

        mockMvc.perform(post(BASE_URL+"/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bad)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.data.customerEmail").exists());
    }

    // ─── GET /orders/{id} ────────────────────────────────────────────────────

    @Test
    @DisplayName("GET /orders/{id} → 200 with order details")
    void getOrder_ShouldReturn200() throws Exception {
        long id = createOrderAndGetId("CUST-200");

        mockMvc.perform(get(BASE_URL +"/get"+ "/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(id))
                .andExpect(jsonPath("$.data.status").value("PENDING"));
    }

    @Test
    @DisplayName("GET /orders/{id} → 404 for unknown ID")
    void getOrder_ShouldReturn404_WhenNotFound() throws Exception {
        mockMvc.perform(get(BASE_URL +"/get"+ "/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false));
    }

    // ─── GET /orders ──────────────────────────────────────────────────────────

    @Test
    @DisplayName("GET /orders → 200 with list")
    void listOrders_ShouldReturn200() throws Exception {
        createOrderAndGetId("CUST-300");

        mockMvc.perform(get(BASE_URL+"/getall"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", not(empty())));
    }

    @Test
    @DisplayName("GET /orders?status=PENDING → returns only PENDING orders")
    void listOrders_FilteredByStatus() throws Exception {
        createOrderAndGetId("CUST-301");

        mockMvc.perform(get(BASE_URL+"/getall").param("status", "PENDING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].status", everyItem(is("PENDING"))));
    }

    // ─── PATCH /orders/{id}/status ───────────────────────────────────────────

    @Test
    @DisplayName("PATCH status → PENDING to PROCESSING succeeds")
    void updateStatus_PendingToProcessing() throws Exception {
        long id = createOrderAndGetId("CUST-400");

        mockMvc.perform(patch(BASE_URL + "/" + id + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateOrderStatusRequest(OrderStatus.PROCESSING, null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PROCESSING"));
    }

    @Test
    @DisplayName("PATCH status → invalid transition returns 400")
    void updateStatus_InvalidTransition_Returns400() throws Exception {
        long id = createOrderAndGetId("CUST-401");

        mockMvc.perform(patch(BASE_URL + "/" + id + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateOrderStatusRequest(OrderStatus.DELIVERED, null))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    // ─── DELETE /orders/{id} ─────────────────────────────────────────────────

    @Test
    @DisplayName("DELETE /orders/{id} → cancels a PENDING order")
    void cancelOrder_ShouldReturn200() throws Exception {
        long id = createOrderAndGetId("CUST-500");

        mockMvc.perform(delete(BASE_URL + "/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"));
    }

    @Test
    @DisplayName("DELETE /orders/{id} → 409 when order is not PENDING")
    void cancelOrder_ShouldReturn409_WhenNotPending() throws Exception {
        long id = createOrderAndGetId("CUST-501");

        // Advance to PROCESSING first
        mockMvc.perform(patch(BASE_URL + "/" + id + "/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        new UpdateOrderStatusRequest(OrderStatus.PROCESSING, null))));

        mockMvc.perform(delete(BASE_URL + "/" + id))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false));
    }
}
