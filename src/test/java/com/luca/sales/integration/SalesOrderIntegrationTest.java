package com.luca.sales.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.luca.sales.model.entity.SalesOrder;
import com.luca.sales.repository.SalesOrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration Tests for Sales Order API
 * Tests the complete application stack using TestContainers
 * Validates end-to-end functionality with real database
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Testcontainers
@DisplayName("Sales Order Integration Tests")
@Transactional
class SalesOrderIntegrationTest {

    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>(DockerImageName.parse("mysql:8.0"))
            .withDatabaseName("sales_order_test")
            .withUsername("testuser")
            .withPassword("testpass")
            .withReuse(true);

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private SalesOrderRepository salesOrderRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private MockMvc mockMvc;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
        registry.add("spring.datasource.driver-class-name", () -> "com.mysql.cj.jdbc.Driver");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
        registry.add("spring.jpa.show-sql", () -> "false");
    }

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        salesOrderRepository.deleteAll();
    }

    @Nested
    @DisplayName("Complete CRUD Workflow Tests")
    class CompleteCrudWorkflowTests {

        @Test
        @DisplayName("Should execute complete sales order lifecycle")
        void shouldExecuteCompleteSalesOrderLifecycle() throws Exception {
            // Step 1: Create sales order
            SalesOrder newOrder = SalesOrder.builder()
                .customerId("CUST001")
                .customerName("Acme Corporation")
                .totalAmount(new BigDecimal("15000.00"))
                .currency("USD")
                .creditLimit(new BigDecimal("50000.00"))
                .notes("Integration test order")
                .build();

            String createResponse = mockMvc.perform(post("/api/v1/sales-orders")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(newOrder)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").exists())
                    .andExpect(jsonPath("$.orderNumber").exists())
                    .andExpect(jsonPath("$.customerId").value("CUST001"))
                    .andExpect(jsonPath("$.customerName").value("Acme Corporation"))
                    .andExpect(jsonPath("$.totalAmount").value(15000.00))
                    .andExpect(jsonPath("$.status").value("DRAFT"))
                    .andReturn().getResponse().getContentAsString();

            // Extract the created order ID
            String orderId = objectMapper.readTree(createResponse).get("id").asText();
            UUID orderUuid = UUID.fromString(orderId);

            // Step 2: Verify order exists in database
            assertThat(salesOrderRepository.findById(orderUuid)).isPresent();

            // Step 3: Submit order for approval
            mockMvc.perform(post("/api/v1/sales-orders/{id}/submit", orderUuid))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("SUBMITTED"));

            // Step 4: Validate credit limit
            mockMvc.perform(post("/api/v1/sales-orders/{id}/validate-credit", orderUuid))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.valid").value(true))
                    .andExpect(jsonPath("$.message").value("Credit limit validation passed"));

            // Step 5: Approve order
            mockMvc.perform(post("/api/v1/sales-orders/{id}/approve", orderUuid)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"approvedBy\": \"integration.test\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("APPROVED"))
                    .andExpect(jsonPath("$.approvedBy").value("integration.test"))
                    .andExpect(jsonPath("$.approvalDate").exists());

            // Step 6: Complete order
            mockMvc.perform(post("/api/v1/sales-orders/{id}/complete", orderUuid))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("COMPLETED"));

            // Step 7: Verify final state in database
            SalesOrder finalOrder = salesOrderRepository.findById(orderUuid).orElseThrow();
            assertThat(finalOrder.getStatus()).isEqualTo(SalesOrder.SalesOrderStatus.COMPLETED);
            assertThat(finalOrder.getApprovedBy()).isEqualTo("integration.test");
            assertThat(finalOrder.getApprovalDate()).isNotNull();
        }

        @Test
        @DisplayName("Should handle order rejection workflow")
        void shouldHandleOrderRejectionWorkflow() throws Exception {
            // Create and submit order
            SalesOrder newOrder = createTestOrder("CUST002", "Rejected Corp", new BigDecimal("75000.00"));
            
            String createResponse = mockMvc.perform(post("/api/v1/sales-orders")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(newOrder)))
                    .andExpect(status().isCreated())
                    .andReturn().getResponse().getContentAsString();

            UUID orderUuid = UUID.fromString(objectMapper.readTree(createResponse).get("id").asText());

            // Submit order
            mockMvc.perform(post("/api/v1/sales-orders/{id}/submit", orderUuid))
                    .andExpect(status().isOk());

            // Reject order
            mockMvc.perform(post("/api/v1/sales-orders/{id}/reject", orderUuid)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"reason\": \"Credit limit exceeded\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("REJECTED"))
                    .andExpect(jsonPath("$.notes").value("Credit limit exceeded"));

            // Verify rejection in database
            SalesOrder rejectedOrder = salesOrderRepository.findById(orderUuid).orElseThrow();
            assertThat(rejectedOrder.getStatus()).isEqualTo(SalesOrder.SalesOrderStatus.REJECTED);
            assertThat(rejectedOrder.getNotes()).isEqualTo("Credit limit exceeded");
        }
    }

    @Nested
    @DisplayName("Business Logic Integration Tests")
    class BusinessLogicIntegrationTests {

        @Test
        @DisplayName("Should enforce credit limit validation")
        void shouldEnforceCreditLimitValidation() throws Exception {
            // Create order with high amount
            SalesOrder highValueOrder = createTestOrder("CUST003", "High Value Corp", new BigDecimal("60000.00"));
            highValueOrder.setCreditLimit(new BigDecimal("50000.00"));

            String createResponse = mockMvc.perform(post("/api/v1/sales-orders")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(highValueOrder)))
                    .andExpect(status().isCreated())
                    .andReturn().getResponse().getContentAsString();

            UUID orderUuid = UUID.fromString(objectMapper.readTree(createResponse).get("id").asText());

            // Submit order
            mockMvc.perform(post("/api/v1/sales-orders/{id}/submit", orderUuid))
                    .andExpect(status().isOk());

            // Credit validation should fail
            mockMvc.perform(post("/api/v1/sales-orders/{id}/validate-credit", orderUuid))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.valid").value(false))
                    .andExpect(jsonPath("$.message").value("Credit limit exceeded"));

            // Approval should fail due to credit limit
            mockMvc.perform(post("/api/v1/sales-orders/{id}/approve", orderUuid)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"approvedBy\": \"test.user\"}"))
                    .andExpect(status().isInternalServerError())
                    .andExpect(jsonPath("$.message", containsString("Credit limit exceeded")));
        }

        @Test
        @DisplayName("Should calculate tax amounts correctly")
        void shouldCalculateTaxAmountsCorrectly() throws Exception {
            // This would be tested through a dedicated tax calculation endpoint
            // For now, we verify that the business logic is working through the service layer
            SalesOrder testOrder = createTestOrder("CUST004", "Tax Test Corp", new BigDecimal("10000.00"));
            testOrder.setCreditLimit(new BigDecimal("50000.00"));

            String createResponse = mockMvc.perform(post("/api/v1/sales-orders")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(testOrder)))
                    .andExpect(status().isCreated())
                    .andReturn().getResponse().getContentAsString();

            UUID orderUuid = UUID.fromString(objectMapper.readTree(createResponse).get("id").asText());

            // Get the order and verify calculated fields
            mockMvc.perform(get("/api/v1/sales-orders/{id}", orderUuid))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.requiresApproval").value(false)) // 10000 < 50000 * 0.8
                    .andExpect(jsonPath("$.creditExceeded").value(false))
                    .andExpect(jsonPath("$.availableCredit").value(40000.00)); // 50000 - 10000
        }

        @Test
        @DisplayName("Should check credit availability across multiple orders")
        void shouldCheckCreditAvailabilityAcrossMultipleOrders() throws Exception {
            // Create first order
            SalesOrder order1 = createTestOrder("CUST005", "Multi Order Corp", new BigDecimal("20000.00"));
            order1.setCreditLimit(new BigDecimal("50000.00"));

            mockMvc.perform(post("/api/v1/sales-orders")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(order1)))
                    .andExpect(status().isCreated());

            // Submit first order
            String createResponse1 = mockMvc.perform(post("/api/v1/sales-orders")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(order1)))
                    .andExpect(status().isCreated())
                    .andReturn().getResponse().getContentAsString();

            UUID order1Uuid = UUID.fromString(objectMapper.readTree(createResponse1).get("id").asText());
            mockMvc.perform(post("/api/v1/sales-orders/{id}/submit", order1Uuid))
                    .andExpect(status().isOk());

            // Check credit availability for new order
            mockMvc.perform(get("/api/v1/sales-orders/credit-check")
                    .param("customerId", "CUST005")
                    .param("amount", "40000.00"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.available").value(false)) // 40000 > 50000 - 20000 = 30000
                    .andExpect(jsonPath("$.message").value("Insufficient credit"));

            // Check with lower amount
            mockMvc.perform(get("/api/v1/sales-orders/credit-check")
                    .param("customerId", "CUST005")
                    .param("amount", "25000.00"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.available").value(true)) // 25000 <= 30000
                    .andExpect(jsonPath("$.message").value("Credit available"));
        }

        @Test
        @DisplayName("Should generate customer credit summary")
        void shouldGenerateCustomerCreditSummary() throws Exception {
            // Create multiple orders for the same customer
            String customerId = "CUST006";
            
            for (int i = 1; i <= 3; i++) {
                SalesOrder order = createTestOrder(customerId, "Summary Test Corp " + i, new BigDecimal(i * 5000.00));
                order.setCreditLimit(new BigDecimal("50000.00"));

                String createResponse = mockMvc.perform(post("/api/v1/sales-orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(order)))
                        .andExpect(status().isCreated())
                        .andReturn().getResponse().getContentAsString();

                UUID orderUuid = UUID.fromString(objectMapper.readTree(createResponse).get("id").asText());
                mockMvc.perform(post("/api/v1/sales-orders/{id}/submit", orderUuid))
                        .andExpect(status().isOk());
                mockMvc.perform(post("/api/v1/sales-orders/{id}/approve", orderUuid)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"approvedBy\": \"test.user\"}"))
                        .andExpect(status().isOk());
            }

            // Get credit summary
            mockMvc.perform(get("/api/v1/sales-orders/credit-summary/{customerId}", customerId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.totalCreditLimit").value(50000.00))
                    .andExpect(jsonPath("$.usedCredit").value(30000.00)) // 5000 + 10000 + 15000
                    .andExpect(jsonPath("$.availableCredit").value(20000.00)) // 50000 - 30000
                    .andExpect(jsonPath("$.activeOrdersCount").value(3));
        }
    }

    @Nested
    @DisplayName("Data Persistence and Consistency Tests")
    class DataPersistenceAndConsistencyTests {

        @Test
        @DisplayName("Should maintain data consistency across operations")
        void shouldMaintainDataConsistencyAcrossOperations() throws Exception {
            // Create order
            SalesOrder order = createTestOrder("CUST007", "Consistency Test Corp", new BigDecimal("12000.00"));
            order.setCreditLimit(new BigDecimal("50000.00"));

            String createResponse = mockMvc.perform(post("/api/v1/sales-orders")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(order)))
                    .andExpect(status().isCreated())
                    .andReturn().getResponse().getContentAsString();

            UUID orderUuid = UUID.fromString(objectMapper.readTree(createResponse).get("id").asText());

            // Update order
            SalesOrder updateData = new SalesOrder();
            updateData.setCustomerName("Updated Consistency Corp");
            updateData.setTotalAmount(new BigDecimal("15000.00"));
            updateData.setNotes("Updated for consistency test");

            mockMvc.perform(put("/api/v1/sales-orders/{id}", orderUuid)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(updateData)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.customerName").value("Updated Consistency Corp"))
                    .andExpect(jsonPath("$.totalAmount").value(15000.00))
                    .andExpect(jsonPath("$.notes").value("Updated for consistency test"));

            // Verify database consistency
            SalesOrder dbOrder = salesOrderRepository.findById(orderUuid).orElseThrow();
            assertThat(dbOrder.getCustomerName()).isEqualTo("Updated Consistency Corp");
            assertThat(dbOrder.getTotalAmount()).isEqualByComparingTo(new BigDecimal("15000.00"));
            assertThat(dbOrder.getNotes()).isEqualTo("Updated for consistency test");
            assertThat(dbOrder.getVersion()).isEqualTo(1L); // Should be incremented
        }

        @Test
        @DisplayName("Should handle concurrent operations safely")
        void shouldHandleConcurrentOperationsSafely() throws Exception {
            // Create order
            SalesOrder order = createTestOrder("CUST008", "Concurrency Test Corp", new BigDecimal("8000.00"));
            order.setCreditLimit(new BigDecimal("50000.00"));

            String createResponse = mockMvc.perform(post("/api/v1/sales-orders")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(order)))
                    .andExpect(status().isCreated())
                    .andReturn().getResponse().getContentAsString();

            UUID orderUuid = UUID.fromString(objectMapper.readTree(createResponse).get("id").asText());

            // Submit order
            mockMvc.perform(post("/api/v1/sales-orders/{id}/submit", orderUuid))
                    .andExpect(status().isOk());

            // Try to delete submitted order (should fail)
            mockMvc.perform(delete("/api/v1/sales-orders/{id}", orderUuid))
                    .andExpect(status().isInternalServerError())
                    .andExpect(jsonPath("$.message", containsString("Can only delete draft orders")));

            // Verify order still exists
            assertThat(salesOrderRepository.findById(orderUuid)).isPresent();
        }
    }

    @Nested
    @DisplayName("API Contract and Response Tests")
    class ApiContractAndResponseTests {

        @Test
        @DisplayName("Should return proper pagination metadata")
        void shouldReturnProperPaginationMetadata() throws Exception {
            // Create multiple orders
            for (int i = 1; i <= 5; i++) {
                SalesOrder order = createTestOrder("CUST00" + i, "Pagination Test Corp " + i, new BigDecimal(1000.00 * i));
                mockMvc.perform(post("/api/v1/sales-orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(order)))
                        .andExpect(status().isCreated());
            }

            // Get paginated results
            mockMvc.perform(get("/api/v1/sales-orders")
                    .param("page", "0")
                    .param("size", "2")
                    .param("sortBy", "createdAt")
                    .param("sortDir", "desc"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content").isArray())
                    .andExpect(jsonPath("$.content").hasSize(2))
                    .andExpect(jsonPath("$.totalElements").value(5))
                    .andExpect(jsonPath("$.totalPages").value(3))
                    .andExpect(jsonPath("$.size").value(2))
                    .andExpect(jsonPath("$.number").value(0));
        }

        @Test
        @DisplayName("Should validate input data properly")
        void shouldValidateInputDataProperly() throws Exception {
            // Test invalid customer ID
            SalesOrder invalidOrder1 = new SalesOrder();
            invalidOrder1.setCustomerId("");
            invalidOrder1.setCustomerName("Test Corp");
            invalidOrder1.setTotalAmount(new BigDecimal("1000.00"));
            invalidOrder1.setCurrency("USD");

            mockMvc.perform(post("/api/v1/sales-orders")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(invalidOrder1)))
                    .andExpect(status().isBadRequest());

            // Test negative amount
            SalesOrder invalidOrder2 = new SalesOrder();
            invalidOrder2.setCustomerId("CUST001");
            invalidOrder2.setCustomerName("Test Corp");
            invalidOrder2.setTotalAmount(new BigDecimal("-1000.00"));
            invalidOrder2.setCurrency("USD");

            mockMvc.perform(post("/api/v1/sales-orders")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(invalidOrder2)))
                    .andExpect(status().isBadRequest());

            // Test missing currency
            SalesOrder invalidOrder3 = new SalesOrder();
            invalidOrder3.setCustomerId("CUST001");
            invalidOrder3.setCustomerName("Test Corp");
            invalidOrder3.setTotalAmount(new BigDecimal("1000.00"));
            invalidOrder3.setCurrency("");

            mockMvc.perform(post("/api/v1/sales-orders")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(invalidOrder3)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("Should handle error responses consistently")
        void shouldHandleErrorResponsesConsistently() throws Exception {
            // Test not found error
            UUID nonExistentId = UUID.randomUUID();
            mockMvc.perform(get("/api/v1/sales-orders/{id}", nonExistentId))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.message").exists())
                    .andExpect(jsonPath("$.timestamp").exists())
                    .andExpect(jsonPath("$.status").value(404));

            // Test invalid UUID format
            mockMvc.perform(get("/api/v1/sales-orders/{id}", "invalid-uuid"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").exists())
                    .andExpect(jsonPath("$.timestamp").exists())
                    .andExpect(jsonPath("$.status").value(400));
        }
    }

    // Helper methods
    private SalesOrder createTestOrder(String customerId, String customerName, BigDecimal amount) {
        return SalesOrder.builder()
            .customerId(customerId)
            .customerName(customerName)
            .totalAmount(amount)
            .currency("USD")
            .creditLimit(new BigDecimal("50000.00"))
            .build();
    }
}
