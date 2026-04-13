package com.luca.sales.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.luca.sales.business.SalesOrderService;
import com.luca.sales.model.entity.SalesOrder;
import com.luca.sales.model.projection.SalesOrderView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Unit Tests for SalesOrderController
 * Tests the Service Binding equivalent layer in SAP RAP architecture
 * Tests REST API endpoints and OData-like operations
 */
@WebMvcTest(SalesOrderController.class)
@DisplayName("SalesOrderController Tests")
class SalesOrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private SalesOrderService salesOrderService;

    @Autowired
    private ObjectMapper objectMapper;

    private SalesOrder testSalesOrder;
    private SalesOrderView testSalesOrderView;
    private UUID testId;

    @BeforeEach
    void setUp() {
        testId = UUID.randomUUID();
        LocalDateTime testTimestamp = LocalDateTime.now();
        
        testSalesOrder = SalesOrder.builder()
            .id(testId)
            .orderNumber("SO-20231201120000-ABC12345")
            .customerId("CUST001")
            .customerName("Acme Corporation")
            .totalAmount(new BigDecimal("15000.00"))
            .currency("USD")
            .status(SalesOrder.SalesOrderStatus.DRAFT)
            .creditLimit(new BigDecimal("50000.00"))
            .notes("Test order")
            .createdAt(testTimestamp)
            .updatedAt(testTimestamp)
            .version(1L)
            .build();

        testSalesOrderView = SalesOrderView.fromEntity(testSalesOrder);
    }

    @Nested
    @DisplayName("CRUD Operations Tests")
    class CrudOperationsTests {

        @Test
        @DisplayName("Should create sales order successfully")
        void shouldCreateSalesOrderSuccessfully() throws Exception {
            // Given
            SalesOrderView createdView = SalesOrderView.fromEntity(testSalesOrder);
            createdView.setId(UUID.randomUUID());
            createdView.setOrderNumber("SO-GENERATED-001");
            
            when(salesOrderService.createSalesOrder(any(SalesOrder.class))).thenReturn(createdView);

            // When & Then
            mockMvc.perform(post("/api/v1/sales-orders")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(testSalesOrder)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").isNotEmpty())
                    .andExpect(jsonPath("$.orderNumber").value("SO-GENERATED-001"))
                    .andExpect(jsonPath("$.customerId").value("CUST001"))
                    .andExpect(jsonPath("$.customerName").value("Acme Corporation"))
                    .andExpect(jsonPath("$.totalAmount").value(15000.00))
                    .andExpect(jsonPath("$.currency").value("USD"))
                    .andExpect(jsonPath("$.status").value("DRAFT"));

            verify(salesOrderService).createSalesOrder(any(SalesOrder.class));
        }

        @Test
        @DisplayName("Should return 400 when creating invalid sales order")
        void shouldReturn400WhenCreatingInvalidSalesOrder() throws Exception {
            // Given
            SalesOrder invalidOrder = new SalesOrder();
            invalidOrder.setCustomerId(""); // Invalid
            invalidOrder.setCustomerName("Test");
            invalidOrder.setTotalAmount(new BigDecimal("1000.00"));

            // When & Then
            mockMvc.perform(post("/api/v1/sales-orders")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(invalidOrder)))
                    .andExpect(status().isBadRequest());

            verify(salesOrderService, never()).createSalesOrder(any());
        }

        @Test
        @DisplayName("Should get sales order by ID successfully")
        void shouldGetSalesOrderByIdSuccessfully() throws Exception {
            // Given
            when(salesOrderService.getSalesOrderById(testId)).thenReturn(testSalesOrderView);

            // When & Then
            mockMvc.perform(get("/api/v1/sales-orders/{id}", testId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(testId.toString()))
                    .andExpect(jsonPath("$.orderNumber").value("SO-20231201120000-ABC12345"))
                    .andExpect(jsonPath("$.customerId").value("CUST001"))
                    .andExpect(jsonPath("$.customerName").value("Acme Corporation"))
                    .andExpect(jsonPath("$.totalAmount").value(15000.00))
                    .andExpect(jsonPath("$.currency").value("USD"))
                    .andExpect(jsonPath("$.status").value("DRAFT"));

            verify(salesOrderService).getSalesOrderById(testId);
        }

        @Test
        @DisplayName("Should return 404 when sales order not found")
        void shouldReturn404WhenSalesOrderNotFound() throws Exception {
            // Given
            UUID nonExistentId = UUID.randomUUID();
            when(salesOrderService.getSalesOrderById(nonExistentId))
                .thenThrow(new RuntimeException("Sales order not found: " + nonExistentId));

            // When & Then
            mockMvc.perform(get("/api/v1/sales-orders/{id}", nonExistentId))
                    .andExpect(status().isNotFound());

            verify(salesOrderService).getSalesOrderById(nonExistentId);
        }

        @Test
        @DisplayName("Should update sales order successfully")
        void shouldUpdateSalesOrderSuccessfully() throws Exception {
            // Given
            SalesOrder updateData = SalesOrder.builder()
                .customerName("Updated Corporation")
                .totalAmount(new BigDecimal("20000.00"))
                .currency("EUR")
                .notes("Updated notes")
                .build();

            SalesOrderView updatedView = SalesOrderView.fromEntity(testSalesOrder);
            updatedView.setCustomerName("Updated Corporation");
            updatedView.setTotalAmount(new BigDecimal("20000.00"));
            updatedView.setCurrency("EUR");
            updatedView.setNotes("Updated notes");

            when(salesOrderService.updateSalesOrder(eq(testId), any(SalesOrder.class))).thenReturn(updatedView);

            // When & Then
            mockMvc.perform(put("/api/v1/sales-orders/{id}", testId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(updateData)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(testId.toString()))
                    .andExpect(jsonPath("$.customerName").value("Updated Corporation"))
                    .andExpect(jsonPath("$.totalAmount").value(20000.00))
                    .andExpect(jsonPath("$.currency").value("EUR"))
                    .andExpect(jsonPath("$.notes").value("Updated notes"));

            verify(salesOrderService).updateSalesOrder(eq(testId), any(SalesOrder.class));
        }

        @Test
        @DisplayName("Should delete sales order successfully")
        void shouldDeleteSalesOrderSuccessfully() throws Exception {
            // Given
            doNothing().when(salesOrderService).deleteSalesOrder(testId);

            // When & Then
            mockMvc.perform(delete("/api/v1/sales-orders/{id}", testId))
                    .andExpect(status().isNoContent());

            verify(salesOrderService).deleteSalesOrder(testId);
        }

        @Test
        @DisplayName("Should get all sales orders with pagination")
        void shouldGetAllSalesOrdersWithPagination() throws Exception {
            // Given
            List<SalesOrderView> orders = List.of(testSalesOrderView);
            Page<SalesOrderView> orderPage = new PageImpl<>(orders);
            
            when(salesOrderService.getAllSalesOrders(any())).thenReturn(orderPage);

            // When & Then
            mockMvc.perform(get("/api/v1/sales-orders")
                    .param("page", "0")
                    .param("size", "20")
                    .param("sortBy", "createdAt")
                    .param("sortDir", "desc"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content").isArray())
                    .andExpect(jsonPath("$.content[0].id").value(testId.toString()))
                    .andExpect(jsonPath("$.content[0].orderNumber").value("SO-20231201120000-ABC12345"))
                    .andExpect(jsonPath("$.totalElements").value(1))
                    .andExpect(jsonPath("$.totalPages").value(1));

            verify(salesOrderService).getAllSalesOrders(any());
        }
    }

    @Nested
    @DisplayName("Validation Endpoint Tests")
    class ValidationEndpointTests {

        @Test
        @DisplayName("Should validate credit limit successfully")
        void shouldValidateCreditLimitSuccessfully() throws Exception {
            // Given
            when(salesOrderService.validateCreditLimit(testId)).thenReturn(true);

            // When & Then
            mockMvc.perform(post("/api/v1/sales-orders/{id}/validate-credit", testId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.valid").value(true))
                    .andExpect(jsonPath("$.salesOrderId").value(testId.toString()))
                    .andExpect(jsonPath("$.message").value("Credit limit validation passed"));

            verify(salesOrderService).validateCreditLimit(testId);
        }

        @Test
        @DisplayName("Should fail credit limit validation")
        void shouldFailCreditLimitValidation() throws Exception {
            // Given
            when(salesOrderService.validateCreditLimit(testId)).thenReturn(false);

            // When & Then
            mockMvc.perform(post("/api/v1/sales-orders/{id}/validate-credit", testId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.valid").value(false))
                    .andExpect(jsonPath("$.salesOrderId").value(testId.toString()))
                    .andExpect(jsonPath("$.message").value("Credit limit exceeded"));

            verify(salesOrderService).validateCreditLimit(testId);
        }
    }

    @Nested
    @DisplayName("Action Endpoint Tests")
    class ActionEndpointTests {

        @Test
        @DisplayName("Should approve order successfully")
        void shouldApproveOrderSuccessfully() throws Exception {
            // Given
            SalesOrderController.ApprovalRequest approvalRequest = new SalesOrderController.ApprovalRequest("john.doe");
            
            SalesOrderView approvedView = SalesOrderView.fromEntity(testSalesOrder);
            approvedView.setStatus(SalesOrder.SalesOrderStatus.APPROVED);
            approvedView.setApprovedBy("john.doe");
            approvedView.setApprovalDate(LocalDateTime.now());
            
            when(salesOrderService.approveOrder(testId, "john.doe")).thenReturn(approvedView);

            // When & Then
            mockMvc.perform(post("/api/v1/sales-orders/{id}/approve", testId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(approvalRequest)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("APPROVED"))
                    .andExpect(jsonPath("$.approvedBy").value("john.doe"))
                    .andExpect(jsonPath("$.approvalDate").isNotEmpty());

            verify(salesOrderService).approveOrder(testId, "john.doe");
        }

        @Test
        @DisplayName("Should reject order successfully")
        void shouldRejectOrderSuccessfully() throws Exception {
            // Given
            SalesOrderController.RejectionRequest rejectionRequest = new SalesOrderController.RejectionRequest("Insufficient credit");
            
            SalesOrderView rejectedView = SalesOrderView.fromEntity(testSalesOrder);
            rejectedView.setStatus(SalesOrder.SalesOrderStatus.REJECTED);
            rejectedView.setNotes("Insufficient credit");
            
            when(salesOrderService.rejectOrder(testId, "Insufficient credit")).thenReturn(rejectedView);

            // When & Then
            mockMvc.perform(post("/api/v1/sales-orders/{id}/reject", testId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(rejectionRequest)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("REJECTED"))
                    .andExpect(jsonPath("$.notes").value("Insufficient credit"));

            verify(salesOrderService).rejectOrder(testId, "Insufficient credit");
        }

        @Test
        @DisplayName("Should submit order successfully")
        void shouldSubmitOrderSuccessfully() throws Exception {
            // Given
            SalesOrderView submittedView = SalesOrderView.fromEntity(testSalesOrder);
            submittedView.setStatus(SalesOrder.SalesOrderStatus.SUBMITTED);
            
            when(salesOrderService.submitOrder(testId)).thenReturn(submittedView);

            // When & Then
            mockMvc.perform(post("/api/v1/sales-orders/{id}/submit", testId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("SUBMITTED"));

            verify(salesOrderService).submitOrder(testId);
        }

        @Test
        @DisplayName("Should complete order successfully")
        void shouldCompleteOrderSuccessfully() throws Exception {
            // Given
            SalesOrderView completedView = SalesOrderView.fromEntity(testSalesOrder);
            completedView.setStatus(SalesOrder.SalesOrderStatus.COMPLETED);
            
            when(salesOrderService.completeOrder(testId)).thenReturn(completedView);

            // When & Then
            mockMvc.perform(post("/api/v1/sales-orders/{id}/complete", testId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("COMPLETED"));

            verify(salesOrderService).completeOrder(testId);
        }

        @Test
        @DisplayName("Should return 400 for invalid approval request")
        void shouldReturn400ForInvalidApprovalRequest() throws Exception {
            // Given
            SalesOrderController.ApprovalRequest invalidRequest = new SalesOrderController.ApprovalRequest(""); // Empty

            // When & Then
            mockMvc.perform(post("/api/v1/sales-orders/{id}/approve", testId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(invalidRequest)))
                    .andExpect(status().isBadRequest());

            verify(salesOrderService, never()).approveOrder(any(), any());
        }
    }

    @Nested
    @DisplayName("Business Operation Endpoint Tests")
    class BusinessOperationEndpointTests {

        @Test
        @DisplayName("Should check credit availability successfully")
        void shouldCheckCreditAvailabilitySuccessfully() throws Exception {
            // Given
            String customerId = "CUST001";
            BigDecimal amount = new BigDecimal("10000.00");
            
            when(salesOrderService.checkCreditAvailability(customerId, amount)).thenReturn(true);

            // When & Then
            mockMvc.perform(get("/api/v1/sales-orders/credit-check")
                    .param("customerId", customerId)
                    .param("amount", "10000.00"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.customerId").value(customerId))
                    .andExpect(jsonPath("$.requestedAmount").value(10000.00))
                    .andExpect(jsonPath("$.available").value(true))
                    .andExpect(jsonPath("$.message").value("Credit available"));

            verify(salesOrderService).checkCreditAvailability(customerId, amount);
        }

        @Test
        @DisplayName("Should fail credit availability check")
        void shouldFailCreditAvailabilityCheck() throws Exception {
            // Given
            String customerId = "CUST001";
            BigDecimal amount = new BigDecimal("50000.00");
            
            when(salesOrderService.checkCreditAvailability(customerId, amount)).thenReturn(false);

            // When & Then
            mockMvc.perform(get("/api/v1/sales-orders/credit-check")
                    .param("customerId", customerId)
                    .param("amount", "50000.00"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.customerId").value(customerId))
                    .andExpect(jsonPath("$.requestedAmount").value(50000.00))
                    .andExpect(jsonPath("$.available").value(false))
                    .andExpect(jsonPath("$.message").value("Insufficient credit"));

            verify(salesOrderService).checkCreditAvailability(customerId, amount);
        }

        @Test
        @DisplayName("Should get customer credit summary successfully")
        void shouldGetCustomerCreditSummarySuccessfully() throws Exception {
            // Given
            String customerId = "CUST001";
            SalesOrderService.CustomerCreditSummary summary = 
                new SalesOrderService.CustomerCreditSummary(
                    new BigDecimal("50000.00"),
                    new BigDecimal("15000.00"),
                    new BigDecimal("35000.00"),
                    2
                );
            
            when(salesOrderService.getCustomerCreditSummary(customerId)).thenReturn(summary);

            // When & Then
            mockMvc.perform(get("/api/v1/sales-orders/credit-summary/{customerId}", customerId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.totalCreditLimit").value(50000.00))
                    .andExpect(jsonPath("$.usedCredit").value(15000.00))
                    .andExpect(jsonPath("$.availableCredit").value(35000.00))
                    .andExpect(jsonPath("$.activeOrdersCount").value(2));

            verify(salesOrderService).getCustomerCreditSummary(customerId);
        }

        @Test
        @DisplayName("Should return 400 for missing credit check parameters")
        void shouldReturn400ForMissingCreditCheckParameters() throws Exception {
            // When & Then
            mockMvc.perform(get("/api/v1/sales-orders/credit-check")
                    .param("customerId", "CUST001"))
                    .andExpect(status().isBadRequest());

            mockMvc.perform(get("/api/v1/sales-orders/credit-check")
                    .param("amount", "10000.00"))
                    .andExpect(status().isBadRequest());

            verify(salesOrderService, never()).checkCreditAvailability(any(), any());
        }
    }

    @Nested
    @DisplayName("OData-like Filtering Tests")
    class ODataLikeFilteringTests {

        @Test
        @DisplayName("Should get sales orders by status")
        void shouldGetSalesOrdersByStatus() throws Exception {
            // Given
            List<SalesOrderView> orders = List.of(testSalesOrderView);
            Page<SalesOrderView> orderPage = new PageImpl<>(orders);
            
            when(salesOrderService.getAllSalesOrders(any())).thenReturn(orderPage);

            // When & Then
            mockMvc.perform(get("/api/v1/sales-orders/by-status")
                    .param("status", "DRAFT")
                    .param("page", "0")
                    .param("size", "20"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content").isArray())
                    .andExpect(jsonPath("$.content[0].status").value("DRAFT"));

            verify(salesOrderService).getAllSalesOrders(any());
        }

        @Test
        @DisplayName("Should return 400 for invalid status parameter")
        void shouldReturn400ForInvalidStatusParameter() throws Exception {
            // When & Then
            mockMvc.perform(get("/api/v1/sales-orders/by-status")
                    .param("status", "INVALID_STATUS")
                    .param("page", "0")
                    .param("size", "20"))
                    .andExpect(status().isBadRequest());

            verify(salesOrderService, never()).getAllSalesOrders(any());
        }
    }

    @Nested
    @DisplayName("Error Handling Tests")
    class ErrorHandlingTests {

        @Test
        @DisplayName("Should handle service exceptions gracefully")
        void shouldHandleServiceExceptionsGracefully() throws Exception {
            // Given
            when(salesOrderService.getSalesOrderById(testId))
                .thenThrow(new RuntimeException("Database connection failed"));

            // When & Then
            mockMvc.perform(get("/api/v1/sales-orders/{id}", testId))
                    .andExpect(status().isInternalServerError());

            verify(salesOrderService).getSalesOrderById(testId);
        }

        @Test
        @DisplayName("Should handle malformed JSON requests")
        void shouldHandleMalformedJsonRequests() throws Exception {
            // When & Then
            mockMvc.perform(post("/api/v1/sales-orders")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{ invalid json }"))
                    .andExpect(status().isBadRequest());

            verify(salesOrderService, never()).createSalesOrder(any());
        }

        @Test
        @DisplayName("Should handle invalid UUID format")
        void shouldHandleInvalidUuidFormat() throws Exception {
            // When & Then
            mockMvc.perform(get("/api/v1/sales-orders/{id}", "invalid-uuid"))
                    .andExpect(status().isBadRequest());

            verify(salesOrderService, never()).getSalesOrderById(any());
        }
    }

    @Nested
    @DisplayName("CORS and Security Tests")
    class CorsAndSecurityTests {

        @Test
        @DisplayName("Should include CORS headers")
        void shouldIncludeCorsHeaders() throws Exception {
            // Given
            when(salesOrderService.getSalesOrderById(testId)).thenReturn(testSalesOrderView);

            // When & Then
            mockMvc.perform(options("/api/v1/sales-orders/{id}", testId))
                    .andExpect(status().isOk())
                    .andExpect(header().exists("Access-Control-Allow-Origin"))
                    .andExpect(header().exists("Access-Control-Allow-Methods"))
                    .andExpect(header().exists("Access-Control-Allow-Headers"));
        }

        @Test
        @DisplayName("Should handle pre-flight requests")
        void shouldHandlePreFlightRequests() throws Exception {
            // When & Then
            mockMvc.perform(options("/api/v1/sales-orders")
                    .header("Access-Control-Request-Method", "POST")
                    .header("Access-Control-Request-Headers", "Content-Type"))
                    .andExpect(status().isOk());
        }
    }
}
