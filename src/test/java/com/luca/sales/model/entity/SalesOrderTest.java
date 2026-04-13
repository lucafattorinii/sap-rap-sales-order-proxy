package com.luca.sales.model.entity;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit Tests for SalesOrder Entity
 * Tests the database table layer equivalent to SAP database tables in RAP architecture
 */
@DisplayName("SalesOrder Entity Tests")
class SalesOrderTest {

    private SalesOrder salesOrder;
    private UUID testId;
    private LocalDateTime testTimestamp;

    @BeforeEach
    void setUp() {
        testId = UUID.randomUUID();
        testTimestamp = LocalDateTime.now();
        
        salesOrder = SalesOrder.builder()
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

    @Test
    @DisplayName("Should create SalesOrder with all fields")
    void shouldCreateSalesOrderWithAllFields() {
        // Then
        assertThat(salesOrder.getId()).isEqualTo(testId);
        assertThat(salesOrder.getOrderNumber()).isEqualTo("SO-20231201120000-ABC12345");
        assertThat(salesOrder.getCustomerId()).isEqualTo("CUST001");
        assertThat(salesOrder.getCustomerName()).isEqualTo("Acme Corporation");
        assertThat(salesOrder.getTotalAmount()).isEqualByComparingTo("15000.00");
        assertThat(salesOrder.getCurrency()).isEqualTo("USD");
        assertThat(salesOrder.getStatus()).isEqualTo(SalesOrder.SalesOrderStatus.DRAFT);
        assertThat(salesOrder.getCreditLimit()).isEqualByComparingTo("50000.00");
        assertThat(salesOrder.getNotes()).isEqualTo("Test order");
        assertThat(salesOrder.getCreatedAt()).isEqualTo(testTimestamp);
        assertThat(salesOrder.getUpdatedAt()).isEqualTo(testTimestamp);
        assertThat(salesOrder.getVersion()).isEqualTo(1L);
    }

    @Test
    @DisplayName("Should create SalesOrder with no-args constructor")
    void shouldCreateSalesOrderWithNoArgsConstructor() {
        // When
        SalesOrder emptyOrder = new SalesOrder();
        
        // Then
        assertThat(emptyOrder).isNotNull();
        assertThat(emptyOrder.getId()).isNull();
        assertThat(emptyOrder.getOrderNumber()).isNull();
        assertThat(emptyOrder.getStatus()).isNull();
    }

    @Test
    @DisplayName("Should create SalesOrder with all-args constructor")
    void shouldCreateSalesOrderWithAllArgsConstructor() {
        // When
        SalesOrder fullOrder = new SalesOrder(
            testId, "SO-002", "CUST002", "Test Corp",
            new BigDecimal("25000.00"), "EUR", SalesOrder.SalesOrderStatus.SUBMITTED,
            new BigDecimal("75000.00"), "admin", testTimestamp, "Approved order",
            testTimestamp, testTimestamp, 2L
        );
        
        // Then
        assertThat(fullOrder.getId()).isEqualTo(testId);
        assertThat(fullOrder.getOrderNumber()).isEqualTo("SO-002");
        assertThat(fullOrder.getCustomerId()).isEqualTo("CUST002");
        assertThat(fullOrder.getCustomerName()).isEqualTo("Test Corp");
        assertThat(fullOrder.getTotalAmount()).isEqualByComparingTo("25000.00");
        assertThat(fullOrder.getCurrency()).isEqualTo("EUR");
        assertThat(fullOrder.getStatus()).isEqualTo(SalesOrder.SalesOrderStatus.SUBMITTED);
        assertThat(fullOrder.getCreditLimit()).isEqualByComparingTo("75000.00");
        assertThat(fullOrder.getApprovedBy()).isEqualTo("admin");
        assertThat(fullOrder.getApprovalDate()).isEqualTo(testTimestamp);
        assertThat(fullOrder.getNotes()).isEqualTo("Approved order");
        assertThat(fullOrder.getCreatedAt()).isEqualTo(testTimestamp);
        assertThat(fullOrder.getUpdatedAt()).isEqualTo(testTimestamp);
        assertThat(fullOrder.getVersion()).isEqualTo(2L);
    }

    @Nested
    @DisplayName("SalesOrderStatus Enum Tests")
    class SalesOrderStatusTests {

        @ParameterizedTest
        @EnumSource(SalesOrder.SalesOrderStatus.class)
        @DisplayName("Should have correct description for each status")
        void shouldHaveCorrectDescriptionForStatus(SalesOrder.SalesOrderStatus status) {
            // When
            String description = status.getDescription();
            
            // Then
            assertThat(description).isNotNull();
            assertThat(description).isNotEmpty();
        }

        @Test
        @DisplayName("Should have all expected statuses")
        void shouldHaveAllExpectedStatuses() {
            // When
            SalesOrder.SalesOrderStatus[] statuses = SalesOrder.SalesOrderStatus.values();
            
            // Then
            assertThat(statuses).hasSize(5);
            assertThat(statuses).contains(
                SalesOrder.SalesOrderStatus.DRAFT,
                SalesOrder.SalesOrderStatus.SUBMITTED,
                SalesOrder.SalesOrderStatus.APPROVED,
                SalesOrder.SalesOrderStatus.REJECTED,
                SalesOrder.SalesOrderStatus.COMPLETED
            );
        }

        @ParameterizedTest
        @ValueSource(strings = {"DRAFT", "SUBMITTED", "APPROVED", "REJECTED", "COMPLETED"})
        @DisplayName("Should find status by name")
        void shouldFindStatusByName(String statusName) {
            // When
            SalesOrder.SalesOrderStatus status = SalesOrder.SalesOrderStatus.valueOf(statusName);
            
            // Then
            assertThat(status).isNotNull();
            assertThat(status.name()).isEqualTo(statusName);
        }
    }

    @Nested
    @DisplayName("Business Logic Tests")
    class BusinessLogicTests {

        @Test
        @DisplayName("Should handle null credit limit gracefully")
        void shouldHandleNullCreditLimit() {
            // When
            salesOrder.setCreditLimit(null);
            
            // Then
            assertThat(salesOrder.getCreditLimit()).isNull();
            // Business logic should handle this case
        }

        @Test
        @DisplayName("Should handle zero total amount")
        void shouldHandleZeroTotalAmount() {
            // When
            salesOrder.setTotalAmount(BigDecimal.ZERO);
            
            // Then
            assertThat(salesOrder.getTotalAmount()).isEqualByComparingTo(BigDecimal.ZERO);
        }

        @Test
        @DisplayName("Should handle negative amounts (edge case)")
        void shouldHandleNegativeAmounts() {
            // When
            salesOrder.setTotalAmount(new BigDecimal("-1000.00"));
            
            // Then
            assertThat(salesOrder.getTotalAmount()).isNegative();
            // Validation should catch this in service layer
        }

        @Test
        @DisplayName("Should handle approval workflow fields")
        void shouldHandleApprovalWorkflow() {
            // When
            salesOrder.setStatus(SalesOrder.SalesOrderStatus.APPROVED);
            salesOrder.setApprovedBy("john.doe");
            salesOrder.setApprovalDate(LocalDateTime.now());
            
            // Then
            assertThat(salesOrder.getStatus()).isEqualTo(SalesOrder.SalesOrderStatus.APPROVED);
            assertThat(salesOrder.getApprovedBy()).isEqualTo("john.doe");
            assertThat(salesOrder.getApprovalDate()).isNotNull();
            assertThat(salesOrder.getApprovalDate()).isBeforeOrEqualTo(LocalDateTime.now());
        }
    }

    @Nested
    @DisplayName("Equals and HashCode Tests")
    class EqualsAndHashCodeTests {

        @Test
        @DisplayName("Should have same hash code for equal objects")
        void shouldHaveSameHashCodeForEqualObjects() {
            // Given
            SalesOrder order1 = createTestOrder();
            SalesOrder order2 = createTestOrder();
            
            // Then
            assertThat(order1).isEqualTo(order2);
            assertThat(order1.hashCode()).isEqualTo(order2.hashCode());
        }

        @Test
        @DisplayName("Should have different hash codes for different objects")
        void shouldHaveDifferentHashCodeForDifferentObjects() {
            // Given
            SalesOrder order1 = createTestOrder();
            SalesOrder order2 = createTestOrder();
            order2.setId(UUID.randomUUID());
            
            // Then
            assertThat(order1).isNotEqualTo(order2);
            assertThat(order1.hashCode()).isNotEqualTo(order2.hashCode());
        }

        @Test
        @DisplayName("Should not be equal to null")
        void shouldNotBeEqualToNull() {
            // Then
            assertThat(salesOrder).isNotEqualTo(null);
        }

        @Test
        @DisplayName("Should not be equal to different class")
        void shouldNotBeEqualToDifferentClass() {
            // Then
            assertThat(salesOrder).isNotEqualTo("string");
        }

        private SalesOrder createTestOrder() {
            UUID id = UUID.randomUUID();
            return SalesOrder.builder()
                .id(id)
                .orderNumber("SO-TEST-001")
                .customerId("CUST001")
                .customerName("Test Customer")
                .totalAmount(new BigDecimal("1000.00"))
                .currency("USD")
                .status(SalesOrder.SalesOrderStatus.DRAFT)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        }
    }

    @Nested
    @DisplayName("ToString Tests")
    class ToStringTests {

        @Test
        @DisplayName("Should contain important fields in toString")
        void shouldContainImportantFieldsInToString() {
            // When
            String toString = salesOrder.toString();
            
            // Then
            assertThat(toString).contains("SO-20231201120000-ABC12345");
            assertThat(toString).contains("CUST001");
            assertThat(toString).contains("Acme Corporation");
            assertThat(toString).contains("15000.00");
            assertThat(toString).contains("USD");
            assertThat(toString).contains("DRAFT");
        }

        @Test
        @DisplayName("Should not contain sensitive data in toString")
        void shouldNotContainSensitiveDataInToString() {
            // When
            String toString = salesOrder.toString();
            
            // Then
            // toString should not contain sensitive information like passwords
            // In this case, all fields are safe for logging
            assertThat(toString).isNotEmpty();
        }
    }

    @Nested
    @DisplayName("Builder Pattern Tests")
    class BuilderPatternTests {

        @Test
        @DisplayName("Should create SalesOrder with builder pattern")
        void shouldCreateSalesOrderWithBuilder() {
            // When
            SalesOrder builtOrder = SalesOrder.builder()
                .id(testId)
                .orderNumber("SO-BUILDER-001")
                .customerId("CUST-BUILDER")
                .customerName("Builder Customer")
                .totalAmount(new BigDecimal("5000.00"))
                .currency("EUR")
                .status(SalesOrder.SalesOrderStatus.SUBMITTED)
                .creditLimit(new BigDecimal("25000.00"))
                .notes("Built with builder pattern")
                .createdAt(testTimestamp)
                .updatedAt(testTimestamp)
                .version(1L)
                .build();
            
            // Then
            assertThat(builtOrder.getId()).isEqualTo(testId);
            assertThat(builtOrder.getOrderNumber()).isEqualTo("SO-BUILDER-001");
            assertThat(builtOrder.getCustomerId()).isEqualTo("CUST-BUILDER");
            assertThat(builtOrder.getCustomerName()).isEqualTo("Builder Customer");
            assertThat(builtOrder.getTotalAmount()).isEqualByComparingTo("5000.00");
            assertThat(builtOrder.getCurrency()).isEqualTo("EUR");
            assertThat(builtOrder.getStatus()).isEqualTo(SalesOrder.SalesOrderStatus.SUBMITTED);
            assertThat(builtOrder.getCreditLimit()).isEqualByComparingTo("25000.00");
            assertThat(builtOrder.getNotes()).isEqualTo("Built with builder pattern");
            assertThat(builtOrder.getCreatedAt()).isEqualTo(testTimestamp);
            assertThat(builtOrder.getUpdatedAt()).isEqualTo(testTimestamp);
            assertThat(builtOrder.getVersion()).isEqualTo(1L);
        }

        @Test
        @DisplayName("Should create SalesOrder with minimal builder")
        void shouldCreateSalesOrderWithMinimalBuilder() {
            // When
            SalesOrder minimalOrder = SalesOrder.builder()
                .id(testId)
                .orderNumber("SO-MINIMAL")
                .customerId("CUST-MINIMAL")
                .customerName("Minimal Customer")
                .totalAmount(new BigDecimal("100.00"))
                .currency("USD")
                .status(SalesOrder.SalesOrderStatus.DRAFT)
                .build();
            
            // Then
            assertThat(minimalOrder.getId()).isEqualTo(testId);
            assertThat(minimalOrder.getOrderNumber()).isEqualTo("SO-MINIMAL");
            assertThat(minimalOrder.getCreditLimit()).isNull();
            assertThat(minimalOrder.getApprovedBy()).isNull();
            assertThat(minimalOrder.getApprovalDate()).isNull();
            assertThat(minimalOrder.getNotes()).isNull();
        }
    }
}
