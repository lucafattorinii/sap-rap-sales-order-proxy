package com.luca.sales.model.projection;

import com.luca.sales.model.entity.SalesOrder;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * CDS View Projection - Represents the data view layer
 * Equivalent to SAP Core Data Services (CDS) View in RAP architecture
 * This projection acts as a "view" of the database entity with calculated fields
 * and business logic applied, similar to how CDS views work in SAP.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SalesOrderView {

    private UUID id;
    private String orderNumber;
    private String customerId;
    private String customerName;
    private BigDecimal totalAmount;
    private String currency;
    private SalesOrder.SalesOrderStatus status;
    private BigDecimal creditLimit;
    private BigDecimal availableCredit;
    private String approvedBy;
    private LocalDateTime approvalDate;
    private String notes;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Long version;

    // Calculated fields - Similar to CDS calculated fields
    private Boolean requiresApproval;
    private Boolean creditExceeded;
    private String statusDescription;
    private Integer daysSinceCreation;

    /**
     * Factory method to create view from entity
     * This represents the mapping between database table and CDS view
     */
    public static SalesOrderView fromEntity(SalesOrder entity) {
        if (entity == null) {
            return null;
        }

        BigDecimal availableCredit = entity.getCreditLimit() != null 
            ? entity.getCreditLimit().subtract(entity.getTotalAmount())
            : BigDecimal.ZERO;

        return SalesOrderView.builder()
            .id(entity.getId())
            .orderNumber(entity.getOrderNumber())
            .customerId(entity.getCustomerId())
            .customerName(entity.getCustomerName())
            .totalAmount(entity.getTotalAmount())
            .currency(entity.getCurrency())
            .status(entity.getStatus())
            .creditLimit(entity.getCreditLimit())
            .availableCredit(availableCredit)
            .approvedBy(entity.getApprovedBy())
            .approvalDate(entity.getApprovalDate())
            .notes(entity.getNotes())
            .createdAt(entity.getCreatedAt())
            .updatedAt(entity.getUpdatedAt())
            .version(entity.getVersion())
            .requiresApproval(entity.getTotalAmount().compareTo(
                entity.getCreditLimit() != null ? entity.getCreditLimit().multiply(BigDecimal.valueOf(0.8)) : BigDecimal.ZERO) > 0)
            .creditExceeded(entity.getCreditLimit() != null && 
                entity.getTotalAmount().compareTo(entity.getCreditLimit()) > 0)
            .statusDescription(entity.getStatus().getDescription())
            .daysSinceCreation(entity.getCreatedAt() != null 
                ? (int) java.time.temporal.ChronoUnit.DAYS.between(entity.getCreatedAt(), LocalDateTime.now())
                : 0)
            .build();
    }
}
