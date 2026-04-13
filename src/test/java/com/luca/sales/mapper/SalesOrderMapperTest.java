package com.luca.sales.mapper;

import com.luca.sales.model.entity.SalesOrder;
import com.luca.sales.model.projection.SalesOrderView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit Tests for SalesOrderMapper
 * Tests the MapStruct mapper that implements CDS view transformations
 * Validates the mapping between database entities and projections
 */
@DisplayName("SalesOrderMapper Tests")
class SalesOrderMapperTest {

    private SalesOrderMapper mapper;
    private SalesOrder testSalesOrder;
    private UUID testId;
    private LocalDateTime testTimestamp;

    @BeforeEach
    void setUp() {
        mapper = Mappers.getMapper(SalesOrderMapper.class);
        testId = UUID.randomUUID();
        testTimestamp = LocalDateTime.now().minusDays(5);
        
        testSalesOrder = SalesOrder.builder()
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

    @Nested
    @DisplayName("Entity to View Mapping Tests")
    class EntityToViewMappingTests {

        @Test
        @DisplayName("Should map entity to view correctly")
        void shouldMapEntityToViewCorrectly() {
            // When
            SalesOrderView view = mapper.toView(testSalesOrder);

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
        @DisplayName("Should calculate available credit correctly")
        void shouldCalculateAvailableCreditCorrectly() {
            // When
            SalesOrderView view = mapper.toView(testSalesOrder);

            // Then
            assertThat(view.getAvailableCredit()).isEqualByComparingTo("35000.00"); // 50000 - 15000
        }

        @Test
        @DisplayName("Should handle null credit limit in available credit calculation")
        void shouldHandleNullCreditLimitInAvailableCreditCalculation() {
            // Given
            testSalesOrder.setCreditLimit(null);

            // When
            SalesOrderView view = mapper.toView(testSalesOrder);

            // Then
            assertThat(view.getAvailableCredit()).isEqualByComparingTo(BigDecimal.ZERO);
        }

        @Test
        @DisplayName("Should determine approval requirement correctly")
        void shouldDetermineApprovalRequirementCorrectly() {
            // When
            SalesOrderView view = mapper.toView(testSalesOrder);

            // Then
            // 15000 > 50000 * 0.8 = 40000? No, so approval should not be required
            assertThat(view.getRequiresApproval()).isFalse();
        }

        @Test
        @DisplayName("Should require approval when amount exceeds 80% of credit limit")
        void shouldRequireApprovalWhenAmountExceeds80PercentOfCreditLimit() {
            // Given
            testSalesOrder.setTotalAmount(new BigDecimal("45000.00")); // > 50000 * 0.8 = 40000

            // When
            SalesOrderView view = mapper.toView(testSalesOrder);

            // Then
            assertThat(view.getRequiresApproval()).isTrue();
        }

        @Test
        @DisplayName("Should require approval when credit limit is null and amount is high")
        void shouldRequireApprovalWhenCreditLimitIsNullAndAmountIsHigh() {
            // Given
            testSalesOrder.setCreditLimit(null);
            testSalesOrder.setTotalAmount(new BigDecimal("15000.00")); // > 10000 default threshold

            // When
            SalesOrderView view = mapper.toView(testSalesOrder);

            // Then
            assertThat(view.getRequiresApproval()).isTrue();
        }

        @Test
        @DisplayName("Should determine if credit is exceeded")
        void shouldDetermineIfCreditIsExceeded() {
            // When
            SalesOrderView view = mapper.toView(testSalesOrder);

            // Then
            // 15000 <= 50000, so credit should not be exceeded
            assertThat(view.getCreditExceeded()).isFalse();
        }

        @Test
        @DisplayName("Should detect credit exceeded when amount exceeds limit")
        void shouldDetectCreditExceededWhenAmountExceedsLimit() {
            // Given
            testSalesOrder.setTotalAmount(new BigDecimal("55000.00")); // > 50000

            // When
            SalesOrderView view = mapper.toView(testSalesOrder);

            // Then
            assertThat(view.getCreditExceeded()).isTrue();
        }

        @Test
        @DisplayName("Should not detect credit exceeded when credit limit is null")
        void shouldNotDetectCreditExceededWhenCreditLimitIsNull() {
            // Given
            testSalesOrder.setCreditLimit(null);

            // When
            SalesOrderView view = mapper.toView(testSalesOrder);

            // Then
            assertThat(view.getCreditExceeded()).isFalse();
        }

        @Test
        @DisplayName("Should provide status description")
        void shouldProvideStatusDescription() {
            // When
            SalesOrderView view = mapper.toView(testSalesOrder);

            // Then
            assertThat(view.getStatusDescription()).isEqualTo("Submitted");
        }

        @Test
        @DisplayName("Should calculate days since creation")
        void shouldCalculateDaysSinceCreation() {
            // When
            SalesOrderView view = mapper.toView(testSalesOrder);

            // Then
            assertThat(view.getDaysSinceCreation()).isGreaterThanOrEqualTo(5);
            assertThat(view.getDaysSinceCreation()).isLessThanOrEqualTo(6); // Allow for test execution time
        }

        @Test
        @DisplayName("Should handle null creation date in days calculation")
        void shouldHandleNullCreationDateInDaysCalculation() {
            // Given
            testSalesOrder.setCreatedAt(null);

            // When
            SalesOrderView view = mapper.toView(testSalesOrder);

            // Then
            assertThat(view.getDaysSinceCreation()).isEqualTo(0);
        }
    }

    @Nested
    @DisplayName("View to Entity Mapping Tests")
    class ViewToEntityMappingTests {

        @Test
        @DisplayName("Should map view to entity correctly")
        void shouldMapViewToEntityCorrectly() {
            // Given
            SalesOrderView view = mapper.toView(testSalesOrder);

            // When
            SalesOrder entity = mapper.toEntity(view);

            // Then
            assertThat(entity).isNotNull();
            assertThat(entity.getCustomerId()).isEqualTo("CUST001");
            assertThat(entity.getCustomerName()).isEqualTo("Acme Corporation");
            assertThat(entity.getTotalAmount()).isEqualByComparingTo("15000.00");
            assertThat(entity.getCurrency()).isEqualTo("USD");
            assertThat(entity.getStatus()).isEqualTo(SalesOrder.SalesOrderStatus.SUBMITTED);
            assertThat(entity.getCreditLimit()).isEqualByComparingTo("50000.00");
            assertThat(entity.getApprovedBy()).isEqualTo("john.doe");
            assertThat(entity.getApprovalDate()).isEqualTo(testTimestamp.plusDays(1));
            assertThat(entity.getNotes()).isEqualTo("Test order with approval");
            
            // System-managed fields should be ignored
            assertThat(entity.getId()).isNull();
            assertThat(entity.getOrderNumber()).isNull();
            assertThat(entity.getCreatedAt()).isNull();
            assertThat(entity.getUpdatedAt()).isNull();
            assertThat(entity.getVersion()).isNull();
        }

        @Test
        @DisplayName("Should map view with null values to entity")
        void shouldMapViewWithNullValuesToEntity() {
            // Given
            SalesOrderView view = SalesOrderView.builder()
                .customerId("CUST002")
                .customerName("Test Corp")
                .totalAmount(new BigDecimal("1000.00"))
                .currency("EUR")
                .status(SalesOrder.SalesOrderStatus.DRAFT)
                .build();

            // When
            SalesOrder entity = mapper.toEntity(view);

            // Then
            assertThat(entity.getCustomerId()).isEqualTo("CUST002");
            assertThat(entity.getCustomerName()).isEqualTo("Test Corp");
            assertThat(entity.getTotalAmount()).isEqualByComparingTo("1000.00");
            assertThat(entity.getCurrency()).isEqualTo("EUR");
            assertThat(entity.getStatus()).isEqualTo(SalesOrder.SalesOrderStatus.DRAFT);
            
            // Optional fields should be null
            assertThat(entity.getCreditLimit()).isNull();
            assertThat(entity.getApprovedBy()).isNull();
            assertThat(entity.getApprovalDate()).isNull();
            assertThat(entity.getNotes()).isNull();
        }
    }

    @Nested
    @DisplayName("List Mapping Tests")
    class ListMappingTests {

        @Test
        @DisplayName("Should map entity list to view list")
        void shouldMapEntityListToViewList() {
            // Given
            List<SalesOrder> entities = List.of(testSalesOrder, createTestOrder("CUST002", "Corp 2"));

            // When
            List<SalesOrderView> views = mapper.toViewList(entities);

            // Then
            assertThat(views).hasSize(2);
            assertThat(views.get(0).getCustomerId()).isEqualTo("CUST001");
            assertThat(views.get(1).getCustomerId()).isEqualTo("CUST002");
        }

        @Test
        @DisplayName("Should map view list to entity list")
        void shouldMapViewListToEntityList() {
            // Given
            List<SalesOrderView> views = List.of(
                mapper.toView(testSalesOrder),
                createTestView("CUST002", "Corp 2")
            );

            // When
            List<SalesOrder> entities = mapper.toEntityList(views);

            // Then
            assertThat(entities).hasSize(2);
            assertThat(entities.get(0).getCustomerId()).isEqualTo("CUST001");
            assertThat(entities.get(1).getCustomerId()).isEqualTo("CUST002");
        }

        @Test
        @DisplayName("Should handle empty lists")
        void shouldHandleEmptyLists() {
            // When & Then
            assertThat(mapper.toViewList(List.of())).isEmpty();
            assertThat(mapper.toEntityList(List.of())).isEmpty();
        }

        @Test
        @DisplayName("Should handle null lists")
        void shouldHandleNullLists() {
            // When & Then
            assertThat(mapper.toViewList(null)).isNull();
            assertThat(mapper.toEntityList(null)).isNull();
        }
    }

    @Nested
    @DisplayName("Update Entity from View Tests")
    class UpdateEntityFromViewTests {

        @Test
        @DisplayName("Should update entity from view")
        void shouldUpdateEntityFromView() {
            // Given
            SalesOrderView view = SalesOrderView.builder()
                .customerName("Updated Corporation")
                .totalAmount(new BigDecimal("20000.00"))
                .currency("EUR")
                .creditLimit(new BigDecimal("60000.00"))
                .notes("Updated notes")
                .build();

            // When
            mapper.updateEntityFromView(view, testSalesOrder);

            // Then
            assertThat(testSalesOrder.getCustomerName()).isEqualTo("Updated Corporation");
            assertThat(testSalesOrder.getTotalAmount()).isEqualByComparingTo("20000.00");
            assertThat(testSalesOrder.getCurrency()).isEqualTo("EUR");
            assertThat(testSalesOrder.getCreditLimit()).isEqualByComparingTo("60000.00");
            assertThat(testSalesOrder.getNotes()).isEqualTo("Updated notes");
            
            // System-managed fields should not be updated
            assertThat(testSalesOrder.getId()).isEqualTo(testId);
            assertThat(testSalesOrder.getOrderNumber()).isEqualTo("SO-20231201120000-ABC12345");
            assertThat(testSalesOrder.getCreatedAt()).isEqualTo(testTimestamp);
            assertThat(testSalesOrder.getUpdatedAt()).isEqualTo(testTimestamp.plusHours(2));
            assertThat(testSalesOrder.getVersion()).isEqualTo(1L);
        }
    }

    @Nested
    @DisplayName("Edge Cases and Boundary Tests")
    class EdgeCasesAndBoundaryTests {

        @Test
        @DisplayName("Should handle null entity mapping")
        void shouldHandleNullEntityMapping() {
            // When
            SalesOrderView view = mapper.toView(null);

            // Then
            assertThat(view).isNull();
        }

        @Test
        @DisplayName("Should handle null view mapping")
        void shouldHandleNullViewMapping() {
            // When
            SalesOrder entity = mapper.toEntity(null);

            // Then
            assertThat(entity).isNull();
        }

        @Test
        @DisplayName("Should handle zero amounts")
        void shouldHandleZeroAmounts() {
            // Given
            testSalesOrder.setTotalAmount(BigDecimal.ZERO);
            testSalesOrder.setCreditLimit(BigDecimal.ZERO);

            // When
            SalesOrderView view = mapper.toView(testSalesOrder);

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
            testSalesOrder.setTotalAmount(new BigDecimal("-1000.00"));
            testSalesOrder.setCreditLimit(new BigDecimal("5000.00"));

            // When
            SalesOrderView view = mapper.toView(testSalesOrder);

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
            testSalesOrder.setTotalAmount(largeAmount);
            testSalesOrder.setCreditLimit(largeAmount.multiply(BigDecimal.TWO));

            // When
            SalesOrderView view = mapper.toView(testSalesOrder);

            // Then
            assertThat(view.getTotalAmount()).isEqualByComparingTo(largeAmount);
            assertThat(view.getCreditLimit()).isEqualByComparingTo(largeAmount.multiply(BigDecimal.TWO));
            assertThat(view.getAvailableCredit()).isEqualByComparingTo(largeAmount);
            assertThat(view.getCreditExceeded()).isFalse();
        }
    }

    // Helper methods
    private SalesOrder createTestOrder(String customerId, String customerName) {
        return SalesOrder.builder()
            .customerId(customerId)
            .customerName(customerName)
            .totalAmount(new BigDecimal("5000.00"))
            .currency("USD")
            .status(SalesOrder.SalesOrderStatus.DRAFT)
            .creditLimit(new BigDecimal("25000.00"))
            .build();
    }

    private SalesOrderView createTestView(String customerId, String customerName) {
        return SalesOrderView.builder()
            .customerId(customerId)
            .customerName(customerName)
            .totalAmount(new BigDecimal("5000.00"))
            .currency("USD")
            .status(SalesOrder.SalesOrderStatus.DRAFT)
            .creditLimit(new BigDecimal("25000.00"))
            .availableCredit(new BigDecimal("20000.00"))
            .requiresApproval(false)
            .creditExceeded(false)
            .statusDescription("Draft")
            .daysSinceCreation(0)
            .build();
    }
}
