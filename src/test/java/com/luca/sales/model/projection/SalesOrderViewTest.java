package com.luca.sales.model.projection;

import com.luca.sales.model.entity.SalesOrder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit Tests for SalesOrderView Projection
 * Tests the CDS View equivalent layer in SAP RAP architecture
 * This projection acts as a "view" of the database entity with calculated fields
 */
@DisplayName("SalesOrderView Projection Tests")
class SalesOrderViewTest {

    private SalesOrder salesOrder;
    private UUID testId;
    private LocalDateTime testTimestamp;

    @BeforeEach
    void setUp() {
        testId = UUID.randomUUID();
        testTimestamp = LocalDateTime.now().minusDays(5);
        
        salesOrder = SalesOrder.builder()
            .id(testId)
            .orderNumber("SO-20231201120000-ABC12345")
            .customerId("CUST001")
            .customerName("Acme Corporation")
            .totalAmount(new BigDecimal("15000.00"))
            .currency("USD")
            .status(SalesOrder.SalesOrderStatus.SUBMITTED)
            .creditLimit(new BigDecimal("50000.00"))
            .approvedBy("john.doe")
            .approvalDate(testTimestamp.plusDays(1))
            .notes("Test order with approval")
            .createdAt(testTimestamp)
            .updatedAt(testTimestamp.plusHours(2))
            .version(1L)
            .build();
    }

    @Test
    @DisplayName("Should create SalesOrderView from entity")
    void shouldCreateSalesOrderViewFromEntity() {
        // When
        SalesOrderView view = SalesOrderView.fromEntity(salesOrder);
        
        // Then
        assertThat(view).isNotNull();
        assertThat(view.getId()).isEqualTo(testId);
        assertThat(view.getOrderNumber()).isEqualTo("SO-20231201120000-ABC12345");
        assertThat(view.getCustomerId()).isEqualTo("CUST001");
        assertThat(view.getCustomerName()).isEqualTo("Acme Corporation");
        assertThat(view.getTotalAmount()).isEqualByComparingTo("15000.00");
        assertThat(view.getCurrency()).isEqualTo("USD");
        assertThat(view.getStatus()).isEqualTo(SalesOrder.SalesOrderStatus.SUBMITTED);
        assertThat(view.getCreditLimit()).isEqualByComparingTo("50000.00");
        assertThat(view.getApprovedBy()).isEqualTo("john.doe");
        assertThat(view.getApprovalDate()).isEqualTo(testTimestamp.plusDays(1));
        assertThat(view.getNotes()).isEqualTo("Test order with approval");
        assertThat(view.getCreatedAt()).isEqualTo(testTimestamp);
        assertThat(view.getUpdatedAt()).isEqualTo(testTimestamp.plusHours(2));
        assertThat(view.getVersion()).isEqualTo(1L);
    }

    @Test
    @DisplayName("Should handle null entity gracefully")
    void shouldHandleNullEntityGracefully() {
        // When
        SalesOrderView view = SalesOrderView.fromEntity(null);
        
        // Then
        assertThat(view).isNull();
    }

    @Test
    @DisplayName("Should calculate available credit correctly")
    void shouldCalculateAvailableCreditCorrectly() {
        // When
        SalesOrderView view = SalesOrderView.fromEntity(salesOrder);
        
        // Then
        assertThat(view.getAvailableCredit()).isEqualByComparingTo("35000.00"); // 50000 - 15000
    }

    @Test
    @DisplayName("Should handle null credit limit in available credit calculation")
    void shouldHandleNullCreditLimitInAvailableCreditCalculation() {
        // Given
        salesOrder.setCreditLimit(null);
        
        // When
        SalesOrderView view = SalesOrderView.fromEntity(salesOrder);
        
        // Then
        assertThat(view.getAvailableCredit()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    @DisplayName("Should determine if approval is required")
    void shouldDetermineIfApprovalIsRequired() {
        // When
        SalesOrderView view = SalesOrderView.fromEntity(salesOrder);
        
        // Then
        // 15000 > 50000 * 0.8 = 40000? No, so approval should not be required
        assertThat(view.getRequiresApproval()).isFalse();
    }

    @Test
    @DisplayName("Should require approval when amount exceeds 80% of credit limit")
    void shouldRequireApprovalWhenAmountExceeds80PercentOfCreditLimit() {
        // Given
        salesOrder.setTotalAmount(new BigDecimal("45000.00")); // > 50000 * 0.8 = 40000
        
        // When
        SalesOrderView view = SalesOrderView.fromEntity(salesOrder);
        
        // Then
        assertThat(view.getRequiresApproval()).isTrue();
    }

    @Test
    @DisplayName("Should require approval when credit limit is null and amount is high")
    void shouldRequireApprovalWhenCreditLimitIsNullAndAmountIsHigh() {
        // Given
        salesOrder.setCreditLimit(null);
        salesOrder.setTotalAmount(new BigDecimal("15000.00")); // > 10000 default threshold
        
        // When
        SalesOrderView view = SalesOrderView.fromEntity(salesOrder);
        
        // Then
        assertThat(view.getRequiresApproval()).isTrue();
    }

    @Test
    @DisplayName("Should not require approval when amount is low and credit limit is null")
    void shouldNotRequireApprovalWhenAmountIsLowAndCreditLimitIsNull() {
        // Given
        salesOrder.setCreditLimit(null);
        salesOrder.setTotalAmount(new BigDecimal("5000.00")); // < 10000 default threshold
        
        // When
        SalesOrderView view = SalesOrderView.fromEntity(salesOrder);
        
        // Then
        assertThat(view.getRequiresApproval()).isFalse();
    }

    @Test
    @DisplayName("Should determine if credit is exceeded")
    void shouldDetermineIfCreditIsExceeded() {
        // When
        SalesOrderView view = SalesOrderView.fromEntity(salesOrder);
        
        // Then
        // 15000 <= 50000, so credit should not be exceeded
        assertThat(view.getCreditExceeded()).isFalse();
    }

    @Test
    @DisplayName("Should detect credit exceeded when amount exceeds limit")
    void shouldDetectCreditExceededWhenAmountExceedsLimit() {
        // Given
        salesOrder.setTotalAmount(new BigDecimal("55000.00")); // > 50000
        
        // When
        SalesOrderView view = SalesOrderView.fromEntity(salesOrder);
        
        // Then
        assertThat(view.getCreditExceeded()).isTrue();
    }

    @Test
    @DisplayName("Should not detect credit exceeded when credit limit is null")
    void shouldNotDetectCreditExceededWhenCreditLimitIsNull() {
        // Given
        salesOrder.setCreditLimit(null);
        
        // When
        SalesOrderView view = SalesOrderView.fromEntity(salesOrder);
        
        // Then
        assertThat(view.getCreditExceeded()).isFalse();
    }

    @Test
    @DisplayName("Should provide status description")
    void shouldProvideStatusDescription() {
        // When
        SalesOrderView view = SalesOrderView.fromEntity(salesOrder);
        
        // Then
        assertThat(view.getStatusDescription()).isEqualTo("Submitted");
    }

    @ParameterizedTest
    @EnumSource(SalesOrder.SalesOrderStatus.class)
    @DisplayName("Should provide correct status description for all statuses")
    void shouldProvideCorrectStatusDescriptionForAllStatuses(SalesOrder.SalesOrderStatus status) {
        // Given
        salesOrder.setStatus(status);
        
        // When
        SalesOrderView view = SalesOrderView.fromEntity(salesOrder);
        
        // Then
        assertThat(view.getStatusDescription()).isEqualTo(status.getDescription());
        assertThat(view.getStatusDescription()).isNotNull();
        assertThat(view.getStatusDescription()).isNotEmpty();
    }

    @Test
    @DisplayName("Should calculate days since creation")
    void shouldCalculateDaysSinceCreation() {
        // When
        SalesOrderView view = SalesOrderView.fromEntity(salesOrder);
        
        // Then
        assertThat(view.getDaysSinceCreation()).isGreaterThanOrEqualTo(5);
        assertThat(view.getDaysSinceCreation()).isLessThanOrEqualTo(6); // Allow for test execution time
    }

    @Test
    @DisplayName("Should handle null creation date in days calculation")
    void shouldHandleNullCreationDateInDaysCalculation() {
        // Given
        salesOrder.setCreatedAt(null);
        
        // When
        SalesOrderView view = SalesOrderView.fromEntity(salesOrder);
        
        // Then
        assertThat(view.getDaysSinceCreation()).isEqualTo(0);
    }

    @Nested
    @DisplayName("Builder Pattern Tests")
    class BuilderPatternTests {

        @Test
        @DisplayName("Should create SalesOrderView with builder pattern")
        void shouldCreateSalesOrderViewWithBuilder() {
            // When
            SalesOrderView view = SalesOrderView.builder()
                .id(testId)
                .orderNumber("SO-VIEW-001")
                .customerId("CUST-VIEW")
                .customerName("View Customer")
                .totalAmount(new BigDecimal("7500.00"))
                .currency("EUR")
                .status(SalesOrder.SalesOrderStatus.APPROVED)
                .creditLimit(new BigDecimal("30000.00"))
                .availableCredit(new BigDecimal("22500.00"))
                .approvedBy("jane.doe")
                .approvalDate(testTimestamp)
                .notes("View with builder")
                .createdAt(testTimestamp)
                .updatedAt(testTimestamp.plusHours(1))
                .version(2L)
                .requiresApproval(false)
                .creditExceeded(false)
                .statusDescription("Approved")
                .daysSinceCreation(3)
                .build();
            
            // Then
            assertThat(view.getId()).isEqualTo(testId);
            assertThat(view.getOrderNumber()).isEqualTo("SO-VIEW-001");
            assertThat(view.getCustomerId()).isEqualTo("CUST-VIEW");
            assertThat(view.getCustomerName()).isEqualTo("View Customer");
            assertThat(view.getTotalAmount()).isEqualByComparingTo("7500.00");
            assertThat(view.getCurrency()).isEqualTo("EUR");
            assertThat(view.getStatus()).isEqualTo(SalesOrder.SalesOrderStatus.APPROVED);
            assertThat(view.getCreditLimit()).isEqualByComparingTo("30000.00");
            assertThat(view.getAvailableCredit()).isEqualByComparingTo("22500.00");
            assertThat(view.getApprovedBy()).isEqualTo("jane.doe");
            assertThat(view.getApprovalDate()).isEqualTo(testTimestamp);
            assertThat(view.getNotes()).isEqualTo("View with builder");
            assertThat(view.getCreatedAt()).isEqualTo(testTimestamp);
            assertThat(view.getUpdatedAt()).isEqualTo(testTimestamp.plusHours(1));
            assertThat(view.getVersion()).isEqualTo(2L);
            assertThat(view.getRequiresApproval()).isFalse();
            assertThat(view.getCreditExceeded()).isFalse();
            assertThat(view.getStatusDescription()).isEqualTo("Approved");
            assertThat(view.getDaysSinceCreation()).isEqualTo(3);
        }

        @Test
        @DisplayName("Should create SalesOrderView with minimal builder")
        void shouldCreateSalesOrderViewWithMinimalBuilder() {
            // When
            SalesOrderView minimalView = SalesOrderView.builder()
                .id(testId)
                .orderNumber("SO-MINIMAL")
                .customerId("CUST-MIN")
                .customerName("Minimal Customer")
                .totalAmount(new BigDecimal("1000.00"))
                .currency("USD")
                .status(SalesOrder.SalesOrderStatus.DRAFT)
                .build();
            
            // Then
            assertThat(minimalView.getId()).isEqualTo(testId);
            assertThat(minimalView.getOrderNumber()).isEqualTo("SO-MINIMAL");
            assertThat(minimalView.getCreditLimit()).isNull();
            assertThat(minimalView.getAvailableCredit()).isNull();
            assertThat(minimalView.getApprovedBy()).isNull();
            assertThat(minimalView.getApprovalDate()).isNull();
            assertThat(minimalView.getNotes()).isNull();
            assertThat(minimalView.getRequiresApproval()).isNull();
            assertThat(minimalView.getCreditExceeded()).isNull();
            assertThat(minimalView.getStatusDescription()).isNull();
            assertThat(minimalView.getDaysSinceCreation()).isNull();
        }
    }

    @Nested
    @DisplayName("Edge Cases and Boundary Tests")
    class EdgeCasesAndBoundaryTests {

        @Test
        @DisplayName("Should handle zero amounts")
        void shouldHandleZeroAmounts() {
            // Given
            salesOrder.setTotalAmount(BigDecimal.ZERO);
            salesOrder.setCreditLimit(BigDecimal.ZERO);
            
            // When
            SalesOrderView view = SalesOrderView.fromEntity(salesOrder);
            
            // Then
            assertThat(view.getTotalAmount()).isEqualByComparingTo(BigDecimal.ZERO);
            assertThat(view.getCreditLimit()).isEqualByComparingTo(BigDecimal.ZERO);
            assertThat(view.getAvailableCredit()).isEqualByComparingTo(BigDecimal.ZERO);
            assertThat(view.getCreditExceeded()).isFalse();
        }

        @Test
        @DisplayName("Should handle negative amounts")
        void shouldHandleNegativeAmounts() {
            // Given
            salesOrder.setTotalAmount(new BigDecimal("-1000.00"));
            salesOrder.setCreditLimit(new BigDecimal("5000.00"));
            
            // When
            SalesOrderView view = SalesOrderView.fromEntity(salesOrder);
            
            // Then
            assertThat(view.getTotalAmount()).isNegative();
            assertThat(view.getAvailableCredit()).isEqualByComparingTo("6000.00"); // 5000 - (-1000)
            assertThat(view.getCreditExceeded()).isFalse();
        }

        @Test
        @DisplayName("Should handle very large amounts")
        void shouldHandleVeryLargeAmounts() {
            // Given
            BigDecimal largeAmount = new BigDecimal("999999999.99");
            salesOrder.setTotalAmount(largeAmount);
            salesOrder.setCreditLimit(largeAmount.multiply(BigDecimal.TWO));
            
            // When
            SalesOrderView view = SalesOrderView.fromEntity(salesOrder);
            
            // Then
            assertThat(view.getTotalAmount()).isEqualByComparingTo(largeAmount);
            assertThat(view.getCreditLimit()).isEqualByComparingTo(largeAmount.multiply(BigDecimal.TWO));
            assertThat(view.getAvailableCredit()).isEqualByComparingTo(largeAmount);
            assertThat(view.getCreditExceeded()).isFalse();
        }

        @Test
        @DisplayName("Should handle exact 80% threshold")
        void shouldHandleExact80PercentThreshold() {
            // Given
            salesOrder.setTotalAmount(new BigDecimal("40000.00")); // Exactly 80% of 50000
            salesOrder.setCreditLimit(new BigDecimal("50000.00"));
            
            // When
            SalesOrderView view = SalesOrderView.fromEntity(salesOrder);
            
            // Then
            assertThat(view.getRequiresApproval()).isFalse(); // Should be false for exactly 80%
        }

        @Test
        @DisplayName("Should handle just over 80% threshold")
        void shouldHandleJustOver80PercentThreshold() {
            // Given
            salesOrder.setTotalAmount(new BigDecimal("40000.01")); // Just over 80% of 50000
            salesOrder.setCreditLimit(new BigDecimal("50000.00"));
            
            // When
            SalesOrderView view = SalesOrderView.fromEntity(salesOrder);
            
            // Then
            assertThat(view.getRequiresApproval()).isTrue(); // Should be true for just over 80%
        }
    }

    @Nested
    @DisplayName("Equals and HashCode Tests")
    class EqualsAndHashCodeTests {

        @Test
        @DisplayName("Should have same hash code for equal objects")
        void shouldHaveSameHashCodeForEqualObjects() {
            // Given
            SalesOrderView view1 = createTestView();
            SalesOrderView view2 = createTestView();
            
            // Then
            assertThat(view1).isEqualTo(view2);
            assertThat(view1.hashCode()).isEqualTo(view2.hashCode());
        }

        @Test
        @DisplayName("Should have different hash codes for different objects")
        void shouldHaveDifferentHashCodeForDifferentObjects() {
            // Given
            SalesOrderView view1 = createTestView();
            SalesOrderView view2 = createTestView();
            view2.setId(UUID.randomUUID());
            
            // Then
            assertThat(view1).isNotEqualTo(view2);
            assertThat(view1.hashCode()).isNotEqualTo(view2.hashCode());
        }

        @Test
        @DisplayName("Should not be equal to null")
        void shouldNotBeEqualToNull() {
            // Given
            SalesOrderView view = createTestView();
            
            // Then
            assertThat(view).isNotEqualTo(null);
        }

        @Test
        @DisplayName("Should not be equal to different class")
        void shouldNotBeEqualToDifferentClass() {
            // Given
            SalesOrderView view = createTestView();
            
            // Then
            assertThat(view).isNotEqualTo("string");
        }

        private SalesOrderView createTestView() {
            return SalesOrderView.builder()
                .id(UUID.randomUUID())
                .orderNumber("SO-TEST-VIEW")
                .customerId("CUST-TEST")
                .customerName("Test Customer")
                .totalAmount(new BigDecimal("1000.00"))
                .currency("USD")
                .status(SalesOrder.SalesOrderStatus.DRAFT)
                .creditLimit(new BigDecimal("5000.00"))
                .availableCredit(new BigDecimal("4000.00"))
                .requiresApproval(false)
                .creditExceeded(false)
                .statusDescription("Draft")
                .daysSinceCreation(0)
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
            SalesOrderView view = SalesOrderView.fromEntity(salesOrder);
            String toString = view.toString();
            
            // Then
            assertThat(toString).contains("SO-20231201120000-ABC12345");
            assertThat(toString).contains("CUST001");
            assertThat(toString).contains("Acme Corporation");
            assertThat(toString).contains("15000.00");
            assertThat(toString).contains("USD");
            assertThat(toString).contains("Submitted");
            assertThat(toString).contains("35000.00"); // Available credit
        }

        @Test
        @DisplayName("Should contain calculated fields in toString")
        void shouldContainCalculatedFieldsInToString() {
            // When
            SalesOrderView view = SalesOrderView.fromEntity(salesOrder);
            String toString = view.toString();
            
            // Then
            assertThat(toString).contains("requiresApproval");
            assertThat(toString).contains("creditExceeded");
            assertThat(toString).contains("statusDescription");
            assertThat(toString).contains("daysSinceCreation");
        }
    }
}
