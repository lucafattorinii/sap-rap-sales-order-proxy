package com.luca.sales.business;

import com.luca.sales.model.entity.SalesOrder;
import com.luca.sales.model.projection.SalesOrderView;
import com.luca.sales.repository.SalesOrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit Tests for SalesOrderService
 * Tests the Behavior Pool equivalent layer in SAP RAP architecture
 * Contains validations, determinations, and business logic
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("SalesOrderService Tests")
class SalesOrderServiceTest {

    @Mock
    private SalesOrderRepository salesOrderRepository;

    @InjectMocks
    private SalesOrderServiceImpl salesOrderService;

    private SalesOrder testSalesOrder;
    private UUID testId;
    private LocalDateTime testTimestamp;

    @BeforeEach
    void setUp() {
        testId = UUID.randomUUID();
        testTimestamp = LocalDateTime.now();
        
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
    }

    @Nested
    @DisplayName("CRUD Operations Tests")
    class CrudOperationsTests {

        @Test
        @DisplayName("Should create sales order successfully")
        void shouldCreateSalesOrderSuccessfully() {
            // Given
            SalesOrder newOrder = createTestOrder("CUST002", "Test Corp", new BigDecimal("8000.00"));
            SalesOrder savedOrder = cloneOrder(newOrder);
            savedOrder.setId(UUID.randomUUID());
            savedOrder.setOrderNumber("SO-GENERATED-001");
            savedOrder.setStatus(SalesOrder.SalesOrderStatus.DRAFT);
            
            when(salesOrderRepository.save(any(SalesOrder.class))).thenReturn(savedOrder);

            // When
            SalesOrderView result = salesOrderService.createSalesOrder(newOrder);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getCustomerId()).isEqualTo("CUST002");
            assertThat(result.getCustomerName()).isEqualTo("Test Corp");
            assertThat(result.getTotalAmount()).isEqualByComparingTo("8000.00");
            assertThat(result.getStatus()).isEqualTo(SalesOrder.SalesOrderStatus.DRAFT);
            assertThat(result.getOrderNumber()).isNotNull();
            assertThat(result.getOrderNumber()).startsWith("SO-");
            
            verify(salesOrderRepository).save(argThat(order -> 
                order.getCustomerId().equals("CUST002") &&
                order.getCustomerName().equals("Test Corp") &&
                order.getTotalAmount().isEqualByComparingTo("8000.00")
            ));
        }

        @Test
        @DisplayName("Should create sales order with submitted status when approval required")
        void shouldCreateSalesOrderWithSubmittedStatusWhenApprovalRequired() {
            // Given
            SalesOrder newOrder = createTestOrder("CUST003", "High Value Corp", new BigDecimal("45000.00"));
            newOrder.setCreditLimit(new BigDecimal("50000.00")); // 45000 > 50000 * 0.8 = 40000
            
            SalesOrder savedOrder = cloneOrder(newOrder);
            savedOrder.setId(UUID.randomUUID());
            savedOrder.setOrderNumber("SO-GENERATED-002");
            savedOrder.setStatus(SalesOrder.SalesOrderStatus.SUBMITTED);
            
            when(salesOrderRepository.save(any(SalesOrder.class))).thenReturn(savedOrder);

            // When
            SalesOrderView result = salesOrderService.createSalesOrder(newOrder);

            // Then
            assertThat(result.getStatus()).isEqualTo(SalesOrder.SalesOrderStatus.SUBMITTED);
            assertThat(result.getRequiresApproval()).isTrue();
        }

        @Test
        @DisplayName("Should update sales order successfully")
        void shouldUpdateSalesOrderSuccessfully() {
            // Given
            SalesOrder existingOrder = cloneOrder(testSalesOrder);
            existingOrder.setStatus(SalesOrder.SalesOrderStatus.DRAFT);
            
            SalesOrder updateData = createTestOrder("CUST001", "Updated Corp", new BigDecimal("20000.00"));
            updateData.setCreditLimit(new BigDecimal("60000.00"));
            updateData.setNotes("Updated notes");
            
            SalesOrder updatedOrder = cloneOrder(existingOrder);
            updatedOrder.setCustomerName("Updated Corp");
            updatedOrder.setTotalAmount(new BigDecimal("20000.00"));
            updatedOrder.setCreditLimit(new BigDecimal("60000.00"));
            updatedOrder.setNotes("Updated notes");
            
            when(salesOrderRepository.findById(testId)).thenReturn(Optional.of(existingOrder));
            when(salesOrderRepository.save(any(SalesOrder.class))).thenReturn(updatedOrder);

            // When
            SalesOrderView result = salesOrderService.updateSalesOrder(testId, updateData);

            // Then
            assertThat(result.getCustomerName()).isEqualTo("Updated Corp");
            assertThat(result.getTotalAmount()).isEqualByComparingTo("20000.00");
            assertThat(result.getCreditLimit()).isEqualByComparingTo("60000.00");
            assertThat(result.getNotes()).isEqualTo("Updated notes");
            
            verify(salesOrderRepository).save(argThat(order -> 
                order.getCustomerName().equals("Updated Corp") &&
                order.getTotalAmount().isEqualByComparingTo("20000.00")
            ));
        }

        @Test
        @DisplayName("Should throw exception when updating approved order")
        void shouldThrowExceptionWhenUpdatingApprovedOrder() {
            // Given
            SalesOrder approvedOrder = cloneOrder(testSalesOrder);
            approvedOrder.setStatus(SalesOrder.SalesOrderStatus.APPROVED);
            
            when(salesOrderRepository.findById(testId)).thenReturn(Optional.of(approvedOrder));

            // When & Then
            assertThatThrownBy(() -> salesOrderService.updateSalesOrder(testId, testSalesOrder))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Cannot update approved or completed order");
        }

        @Test
        @DisplayName("Should delete sales order successfully")
        void shouldDeleteSalesOrderSuccessfully() {
            // Given
            SalesOrder draftOrder = cloneOrder(testSalesOrder);
            draftOrder.setStatus(SalesOrder.SalesOrderStatus.DRAFT);
            
            when(salesOrderRepository.findById(testId)).thenReturn(Optional.of(draftOrder));
            doNothing().when(salesOrderRepository).delete(draftOrder);

            // When
            salesOrderService.deleteSalesOrder(testId);

            // Then
            verify(salesOrderRepository).delete(draftOrder);
        }

        @Test
        @DisplayName("Should throw exception when deleting non-draft order")
        void shouldThrowExceptionWhenDeletingNonDraftOrder() {
            // Given
            SalesOrder submittedOrder = cloneOrder(testSalesOrder);
            submittedOrder.setStatus(SalesOrder.SalesOrderStatus.SUBMITTED);
            
            when(salesOrderRepository.findById(testId)).thenReturn(Optional.of(submittedOrder));

            // When & Then
            assertThatThrownBy(() -> salesOrderService.deleteSalesOrder(testId))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Can only delete draft orders");
        }

        @Test
        @DisplayName("Should get sales order by ID")
        void shouldGetSalesOrderById() {
            // Given
            when(salesOrderRepository.findById(testId)).thenReturn(Optional.of(testSalesOrder));

            // When
            SalesOrderView result = salesOrderService.getSalesOrderById(testId);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getId()).isEqualTo(testId);
            assertThat(result.getOrderNumber()).isEqualTo("SO-20231201120000-ABC12345");
            assertThat(result.getCustomerId()).isEqualTo("CUST001");
        }

        @Test
        @DisplayName("Should throw exception when sales order not found")
        void shouldThrowExceptionWhenSalesOrderNotFound() {
            // Given
            UUID nonExistentId = UUID.randomUUID();
            when(salesOrderRepository.findById(nonExistentId)).thenReturn(Optional.empty());

            // When & Then
            assertThatThrownBy(() -> salesOrderService.getSalesOrderById(nonExistentId))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Sales order not found: " + nonExistentId);
        }

        @Test
        @DisplayName("Should get all sales orders with pagination")
        void shouldGetAllSalesOrdersWithPagination() {
            // Given
            Pageable pageable = PageRequest.of(0, 20);
            List<SalesOrder> orders = List.of(testSalesOrder, createTestOrder("CUST002", "Corp 2", new BigDecimal("5000.00")));
            Page<SalesOrder> orderPage = new PageImpl<>(orders, pageable, 2);
            
            when(salesOrderRepository.findAll(pageable)).thenReturn(orderPage);

            // When
            Page<SalesOrderView> result = salesOrderService.getAllSalesOrders(pageable);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getContent()).hasSize(2);
            assertThat(result.getTotalElements()).isEqualTo(2);
            assertThat(result.getContent().get(0).getCustomerId()).isEqualTo("CUST001");
            assertThat(result.getContent().get(1).getCustomerId()).isEqualTo("CUST002");
        }
    }

    @Nested
    @DisplayName("Validation Tests")
    class ValidationTests {

        @Test
        @DisplayName("Should validate credit limit successfully")
        void shouldValidateCreditLimitSuccessfully() {
            // Given
            when(salesOrderRepository.findById(testId)).thenReturn(Optional.of(testSalesOrder));

            // When
            boolean result = salesOrderService.validateCreditLimit(testId);

            // Then
            assertThat(result).isTrue(); // 15000 <= 50000
        }

        @Test
        @DisplayName("Should fail credit limit validation")
        void shouldFailCreditLimitValidation() {
            // Given
            SalesOrder orderWithExceededLimit = cloneOrder(testSalesOrder);
            orderWithExceededLimit.setTotalAmount(new BigDecimal("55000.00")); // > 50000
            
            when(salesOrderRepository.findById(testId)).thenReturn(Optional.of(orderWithExceededLimit));

            // When
            boolean result = salesOrderService.validateCreditLimit(testId);

            // Then
            assertThat(result).isFalse();
        }

        @Test
        @DisplayName("Should pass credit validation when no credit limit set")
        void shouldPassCreditValidationWhenNoCreditLimitSet() {
            // Given
            SalesOrder orderWithoutLimit = cloneOrder(testSalesOrder);
            orderWithoutLimit.setCreditLimit(null);
            
            when(salesOrderRepository.findById(testId)).thenReturn(Optional.of(orderWithoutLimit));

            // When
            boolean result = salesOrderService.validateCreditLimit(testId);

            // Then
            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("Should validate order data successfully")
        void shouldValidateOrderDataSuccessfully() {
            // Given
            SalesOrder validOrder = createTestOrder("CUST001", "Valid Corp", new BigDecimal("1000.00"));
            validOrder.setCurrency("USD");

            // When & Then
            assertDoesNotThrow(() -> salesOrderService.validateOrderData(validOrder));
        }

        @ParameterizedTest
        @ValueSource(strings = {"", "   "})
        @DisplayName("Should throw exception for empty customer ID")
        void shouldThrowExceptionForEmptyCustomerId(String customerId) {
            // Given
            SalesOrder invalidOrder = createTestOrder(customerId, "Test Corp", new BigDecimal("1000.00"));

            // When & Then
            assertThatThrownBy(() -> salesOrderService.validateOrderData(invalidOrder))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Customer ID is required");
        }

        @ParameterizedTest
        @ValueSource(strings = {"", "   "})
        @DisplayName("Should throw exception for empty customer name")
        void shouldThrowExceptionForEmptyCustomerName(String customerName) {
            // Given
            SalesOrder invalidOrder = createTestOrder("CUST001", customerName, new BigDecimal("1000.00"));

            // When & Then
            assertThatThrownBy(() -> salesOrderService.validateOrderData(invalidOrder))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Customer name is required");
        }

        @Test
        @DisplayName("Should throw exception for null or zero total amount")
        void shouldThrowExceptionForNullOrZeroTotalAmount() {
            // Given
            SalesOrder invalidOrder1 = createTestOrder("CUST001", "Test Corp", null);
            SalesOrder invalidOrder2 = createTestOrder("CUST001", "Test Corp", BigDecimal.ZERO);
            SalesOrder invalidOrder3 = createTestOrder("CUST001", "Test Corp", new BigDecimal("-100.00"));

            // When & Then
            assertThatThrownBy(() -> salesOrderService.validateOrderData(invalidOrder1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Total amount must be greater than zero");
            
            assertThatThrownBy(() -> salesOrderService.validateOrderData(invalidOrder2))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Total amount must be greater than zero");
            
            assertThatThrownBy(() -> salesOrderService.validateOrderData(invalidOrder3))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Total amount must be greater than zero");
        }

        @ParameterizedTest
        @ValueSource(strings = {"", "   "})
        @DisplayName("Should throw exception for empty currency")
        void shouldThrowExceptionForEmptyCurrency(String currency) {
            // Given
            SalesOrder invalidOrder = createTestOrder("CUST001", "Test Corp", new BigDecimal("1000.00"));
            invalidOrder.setCurrency(currency);

            // When & Then
            assertThatThrownBy(() -> salesOrderService.validateOrderData(invalidOrder))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Currency is required");
        }
    }

    @Nested
    @DisplayName("Determination Tests")
    class DeterminationTests {

        @Test
        @DisplayName("Should calculate tax amount for standard rate")
        void shouldCalculateTaxAmountForStandardRate() {
            // When
            BigDecimal tax = salesOrderService.calculateTaxAmount(new BigDecimal("1000.00"), "STANDARD");

            // Then
            assertThat(tax).isEqualByComparingTo("210.00"); // 1000 * 0.21
        }

        @Test
        @DisplayName("Should calculate tax amount for reduced rate")
        void shouldCalculateTaxAmountForReducedRate() {
            // When
            BigDecimal tax = salesOrderService.calculateTaxAmount(new BigDecimal("1000.00"), "REDUCED");

            // Then
            assertThat(tax).isEqualByComparingTo("100.00"); // 1000 * 0.10
        }

        @Test
        @DisplayName("Should calculate zero tax for exempt rate")
        void shouldCalculateZeroTaxForExemptRate() {
            // When
            BigDecimal tax = salesOrderService.calculateTaxAmount(new BigDecimal("1000.00"), "EXEMPT");

            // Then
            assertThat(tax).isEqualByComparingTo(BigDecimal.ZERO);
        }

        @Test
        @DisplayName("Should use standard rate for unknown tax code")
        void shouldUseStandardRateForUnknownTaxCode() {
            // When
            BigDecimal tax = salesOrderService.calculateTaxAmount(new BigDecimal("1000.00"), "UNKNOWN");

            // Then
            assertThat(tax).isEqualByComparingTo("210.00"); // Default to standard rate
        }

        @Test
        @DisplayName("Should determine approval requirement correctly")
        void shouldDetermineApprovalRequirementCorrectly() {
            // When
            boolean requiresApproval1 = salesOrderService.determineApprovalRequired(
                new BigDecimal("30000.00"), new BigDecimal("50000.00")); // 30000 < 50000 * 0.8 = 40000
            boolean requiresApproval2 = salesOrderService.determineApprovalRequired(
                new BigDecimal("45000.00"), new BigDecimal("50000.00")); // 45000 > 40000
            
            // Then
            assertThat(requiresApproval1).isFalse();
            assertThat(requiresApproval2).isTrue();
        }

        @Test
        @DisplayName("Should use default threshold when credit limit is null")
        void shouldUseDefaultThresholdWhenCreditLimitIsNull() {
            // When
            boolean requiresApproval1 = salesOrderService.determineApprovalRequired(
                new BigDecimal("8000.00"), null); // < 10000 default
            boolean requiresApproval2 = salesOrderService.determineApprovalRequired(
                new BigDecimal("15000.00"), null); // > 10000 default
            
            // Then
            assertThat(requiresApproval1).isFalse();
            assertThat(requiresApproval2).isTrue();
        }

        @Test
        @DisplayName("Should generate unique order numbers")
        void shouldGenerateUniqueOrderNumbers() {
            // When
            String orderNumber1 = salesOrderService.determineOrderNumber();
            String orderNumber2 = salesOrderService.determineOrderNumber();

            // Then
            assertThat(orderNumber1).isNotEqualTo(orderNumber2);
            assertThat(orderNumber1).startsWith("SO-");
            assertThat(orderNumber2).startsWith("SO-");
            assertThat(orderNumber1).hasSizeGreaterThan(15); // SO-YYYYMMDDHHMMSS-XXXXXXXX
        }
    }

    @Nested
    @DisplayName("Action Tests")
    class ActionTests {

        @Test
        @DisplayName("Should approve order successfully")
        void shouldApproveOrderSuccessfully() {
            // Given
            SalesOrder submittedOrder = cloneOrder(testSalesOrder);
            submittedOrder.setStatus(SalesOrder.SalesOrderStatus.SUBMITTED);
            
            SalesOrder approvedOrder = cloneOrder(submittedOrder);
            approvedOrder.setStatus(SalesOrder.SalesOrderStatus.APPROVED);
            approvedOrder.setApprovedBy("john.doe");
            approvedOrder.setApprovalDate(LocalDateTime.now());
            
            when(salesOrderRepository.findById(testId)).thenReturn(Optional.of(submittedOrder));
            when(salesOrderRepository.save(any(SalesOrder.class))).thenReturn(approvedOrder);

            // When
            SalesOrderView result = salesOrderService.approveOrder(testId, "john.doe");

            // Then
            assertThat(result.getStatus()).isEqualTo(SalesOrder.SalesOrderStatus.APPROVED);
            assertThat(result.getApprovedBy()).isEqualTo("john.doe");
            assertThat(result.getApprovalDate()).isNotNull();
            
            verify(salesOrderRepository).save(argThat(order -> 
                order.getStatus() == SalesOrder.SalesOrderStatus.APPROVED &&
                order.getApprovedBy().equals("john.doe") &&
                order.getApprovalDate() != null
            ));
        }

        @Test
        @DisplayName("Should throw exception when approving non-submitted order")
        void shouldThrowExceptionWhenApprovingNonSubmittedOrder() {
            // Given
            SalesOrder draftOrder = cloneOrder(testSalesOrder);
            draftOrder.setStatus(SalesOrder.SalesOrderStatus.DRAFT);
            
            when(salesOrderRepository.findById(testId)).thenReturn(Optional.of(draftOrder));

            // When & Then
            assertThatThrownBy(() -> salesOrderService.approveOrder(testId, "john.doe"))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Only submitted orders can be approved");
        }

        @Test
        @DisplayName("Should throw exception when approving order with exceeded credit")
        void shouldThrowExceptionWhenApprovingOrderWithExceededCredit() {
            // Given
            SalesOrder submittedOrder = cloneOrder(testSalesOrder);
            submittedOrder.setStatus(SalesOrder.SalesOrderStatus.SUBMITTED);
            submittedOrder.setTotalAmount(new BigDecimal("55000.00")); // > 50000 credit limit
            
            when(salesOrderRepository.findById(testId)).thenReturn(Optional.of(submittedOrder));

            // When & Then
            assertThatThrownBy(() -> salesOrderService.approveOrder(testId, "john.doe"))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Cannot approve order: Credit limit exceeded");
        }

        @Test
        @DisplayName("Should reject order successfully")
        void shouldRejectOrderSuccessfully() {
            // Given
            SalesOrder submittedOrder = cloneOrder(testSalesOrder);
            submittedOrder.setStatus(SalesOrder.SalesOrderStatus.SUBMITTED);
            
            SalesOrder rejectedOrder = cloneOrder(submittedOrder);
            rejectedOrder.setStatus(SalesOrder.SalesOrderStatus.REJECTED);
            rejectedOrder.setNotes("Insufficient credit");
            
            when(salesOrderRepository.findById(testId)).thenReturn(Optional.of(submittedOrder));
            when(salesOrderRepository.save(any(SalesOrder.class))).thenReturn(rejectedOrder);

            // When
            SalesOrderView result = salesOrderService.rejectOrder(testId, "Insufficient credit");

            // Then
            assertThat(result.getStatus()).isEqualTo(SalesOrder.SalesOrderStatus.REJECTED);
            assertThat(result.getNotes()).isEqualTo("Insufficient credit");
        }

        @Test
        @DisplayName("Should submit order successfully")
        void shouldSubmitOrderSuccessfully() {
            // Given
            SalesOrder draftOrder = cloneOrder(testSalesOrder);
            draftOrder.setStatus(SalesOrder.SalesOrderStatus.DRAFT);
            
            SalesOrder submittedOrder = cloneOrder(draftOrder);
            submittedOrder.setStatus(SalesOrder.SalesOrderStatus.SUBMITTED);
            
            when(salesOrderRepository.findById(testId)).thenReturn(Optional.of(draftOrder));
            when(salesOrderRepository.save(any(SalesOrder.class))).thenReturn(submittedOrder);

            // When
            SalesOrderView result = salesOrderService.submitOrder(testId);

            // Then
            assertThat(result.getStatus()).isEqualTo(SalesOrder.SalesOrderStatus.SUBMITTED);
        }

        @Test
        @DisplayName("Should complete order successfully")
        void shouldCompleteOrderSuccessfully() {
            // Given
            SalesOrder approvedOrder = cloneOrder(testSalesOrder);
            approvedOrder.setStatus(SalesOrder.SalesOrderStatus.APPROVED);
            
            SalesOrder completedOrder = cloneOrder(approvedOrder);
            completedOrder.setStatus(SalesOrder.SalesOrderStatus.COMPLETED);
            
            when(salesOrderRepository.findById(testId)).thenReturn(Optional.of(approvedOrder));
            when(salesOrderRepository.save(any(SalesOrder.class))).thenReturn(completedOrder);

            // When
            SalesOrderView result = salesOrderService.completeOrder(testId);

            // Then
            assertThat(result.getStatus()).isEqualTo(SalesOrder.SalesOrderStatus.COMPLETED);
        }

        @Test
        @DisplayName("Should throw exception when completing non-approved order")
        void shouldThrowExceptionWhenCompletingNonApprovedOrder() {
            // Given
            SalesOrder submittedOrder = cloneOrder(testSalesOrder);
            submittedOrder.setStatus(SalesOrder.SalesOrderStatus.SUBMITTED);
            
            when(salesOrderRepository.findById(testId)).thenReturn(Optional.of(submittedOrder));

            // When & Then
            assertThatThrownBy(() -> salesOrderService.completeOrder(testId))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Only approved orders can be completed");
        }
    }

    @Nested
    @DisplayName("Business Operation Tests")
    class BusinessOperationTests {

        @Test
        @DisplayName("Should check credit availability successfully")
        void shouldCheckCreditAvailabilitySuccessfully() {
            // Given
            String customerId = "CUST001";
            BigDecimal orderAmount = new BigDecimal("10000.00");
            
            List<SalesOrder> existingOrders = List.of(
                createTestOrder(customerId, "Corp 1", new BigDecimal("5000.00")),
                createTestOrder(customerId, "Corp 2", new BigDecimal("10000.00"))
            );
            
            when(salesOrderRepository.findByCustomerIdAndStatusIn(eq(customerId), any()))
                .thenReturn(existingOrders);
            when(salesOrderRepository.findTopByCustomerIdOrderByCreatedAtDesc(customerId))
                .thenReturn(Optional.of(createTestOrder(customerId, "Main Corp", new BigDecimal("0.00"))));

            // When
            boolean available = salesOrderService.checkCreditAvailability(customerId, orderAmount);

            // Then
            assertThat(available).isTrue(); // 10000 <= 50000 - (5000 + 10000) = 35000
        }

        @Test
        @DisplayName("Should fail credit availability check")
        void shouldFailCreditAvailabilityCheck() {
            // Given
            String customerId = "CUST001";
            BigDecimal orderAmount = new BigDecimal("40000.00");
            
            List<SalesOrder> existingOrders = List.of(
                createTestOrder(customerId, "Corp 1", new BigDecimal("20000.00"))
            );
            
            when(salesOrderRepository.findByCustomerIdAndStatusIn(eq(customerId), any()))
                .thenReturn(existingOrders);
            when(salesOrderRepository.findTopByCustomerIdOrderByCreatedAtDesc(customerId))
                .thenReturn(Optional.of(createTestOrder(customerId, "Main Corp", new BigDecimal("0.00"))));

            // When
            boolean available = salesOrderService.checkCreditAvailability(customerId, orderAmount);

            // Then
            assertThat(available).isFalse(); // 40000 > 50000 - 20000 = 30000
        }

        @Test
        @DisplayName("Should get customer credit summary")
        void shouldGetCustomerCreditSummary() {
            // Given
            String customerId = "CUST001";
            
            List<SalesOrder> activeOrders = List.of(
                createTestOrder(customerId, "Corp 1", new BigDecimal("10000.00")),
                createTestOrder(customerId, "Corp 2", new BigDecimal("15000.00"))
            );
            
            SalesOrder mainOrder = createTestOrder(customerId, "Main Corp", new BigDecimal("0.00"));
            mainOrder.setCreditLimit(new BigDecimal("50000.00"));
            
            when(salesOrderRepository.findByCustomerIdAndStatusIn(eq(customerId), any()))
                .thenReturn(activeOrders);
            when(salesOrderRepository.findTopByCustomerIdOrderByCreatedAtDesc(customerId))
                .thenReturn(Optional.of(mainOrder));

            // When
            SalesOrderService.CustomerCreditSummary summary = salesOrderService.getCustomerCreditSummary(customerId);

            // Then
            assertThat(summary.getTotalCreditLimit()).isEqualByComparingTo("50000.00");
            assertThat(summary.getUsedCredit()).isEqualByComparingTo("25000.00");
            assertThat(summary.getAvailableCredit()).isEqualByComparingTo("25000.00");
            assertThat(summary.getActiveOrdersCount()).isEqualTo(2);
        }

        @Test
        @DisplayName("Should use default credit limit when customer not found")
        void shouldUseDefaultCreditLimitWhenCustomerNotFound() {
            // Given
            String customerId = "NEWCUST";
            BigDecimal orderAmount = new BigDecimal("30000.00");
            
            when(salesOrderRepository.findByCustomerIdAndStatusIn(eq(customerId), any()))
                .thenReturn(List.of());
            when(salesOrderRepository.findTopByCustomerIdOrderByCreatedAtDesc(customerId))
                .thenReturn(Optional.empty());

            // When
            boolean available = salesOrderService.checkCreditAvailability(customerId, orderAmount);

            // Then
            assertThat(available).isTrue(); // 30000 <= 50000 default limit
        }
    }

    // Helper methods
    private SalesOrder createTestOrder(String customerId, String customerName, BigDecimal amount) {
        return SalesOrder.builder()
            .customerId(customerId)
            .customerName(customerName)
            .totalAmount(amount)
            .currency("USD")
            .status(SalesOrder.SalesOrderStatus.DRAFT)
            .creditLimit(new BigDecimal("50000.00"))
            .build();
    }

    private SalesOrder cloneOrder(SalesOrder original) {
        return SalesOrder.builder()
            .id(original.getId())
            .orderNumber(original.getOrderNumber())
            .customerId(original.getCustomerId())
            .customerName(original.getCustomerName())
            .totalAmount(original.getTotalAmount())
            .currency(original.getCurrency())
            .status(original.getStatus())
            .creditLimit(original.getCreditLimit())
            .approvedBy(original.getApprovedBy())
            .approvalDate(original.getApprovalDate())
            .notes(original.getNotes())
            .createdAt(original.getCreatedAt())
            .updatedAt(original.getUpdatedAt())
            .version(original.getVersion())
            .build();
    }
}
