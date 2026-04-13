package com.luca.sales.business;

import com.luca.sales.model.entity.SalesOrder;
import com.luca.sales.model.projection.SalesOrderView;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Behavior Pool - Business Logic Layer
 * Equivalent to SAP Behavior Definition (BDEF) and Behavior Pool in RAP architecture
 * Contains validations, determinations, and actions as defined in SAP RAP
 */
public interface SalesOrderService {

    // CRUD Operations - Standard behavior
    SalesOrderView createSalesOrder(SalesOrder salesOrder);
    SalesOrderView updateSalesOrder(UUID id, SalesOrder salesOrder);
    void deleteSalesOrder(UUID id);
    SalesOrderView getSalesOrderById(UUID id);
    Page<SalesOrderView> getAllSalesOrders(Pageable pageable);

    // VALIDATIONS - SAP RAP Validation Behavior
    /**
     * Validation: validateCreditLimit
     * Validates if the sales order exceeds customer credit limit
     * Equivalent to SAP RAP validation logic
     */
    boolean validateCreditLimit(UUID salesOrderId);

    /**
     * Validation: validateOrderData
     * Validates business rules before saving
     */
    void validateOrderData(SalesOrder salesOrder);

    // DETERMINATIONS - SAP RAP Determination Behavior
    /**
     * Determination: calculateTaxAmount
     * Automatically calculates tax amounts (determination logic)
     */
    BigDecimal calculateTaxAmount(BigDecimal netAmount, String taxCode);

    /**
     * Determination: determineApprovalRequired
     * Automatically determines if approval is required based on amount
     */
    boolean determineApprovalRequired(BigDecimal amount, BigDecimal creditLimit);

    /**
     * Determination: determineOrderNumber
     * Automatically generates order number
     */
    String determineOrderNumber();

    // ACTIONS - SAP RAP Action Behavior
    /**
     * Action: approveOrder
     * Changes the status to approved and records approver
     * Equivalent to SAP RAP action method
     */
    SalesOrderView approveOrder(UUID salesOrderId, String approvedBy);

    /**
     * Action: rejectOrder
     * Changes the status to rejected with reason
     */
    SalesOrderView rejectOrder(UUID salesOrderId, String reason);

    /**
     * Action: submitOrder
     * Submits order for approval process
     */
    SalesOrderView submitOrder(UUID salesOrderId);

    /**
     * Action: completeOrder
     * Marks order as completed
     */
    SalesOrderView completeOrder(UUID salesOrderId);

    // Business Operations - Complex business scenarios
    /**
     * Business Operation: checkCreditAvailability
     * Checks if customer has sufficient credit for new order
     */
    boolean checkCreditAvailability(String customerId, BigDecimal orderAmount);

    /**
     * Business Operation: getCustomerCreditSummary
     * Returns customer credit information summary
     */
    CustomerCreditSummary getCustomerCreditSummary(String customerId);

    // Inner class for complex return types
    class CustomerCreditSummary {
        private final BigDecimal totalCreditLimit;
        private final BigDecimal usedCredit;
        private final BigDecimal availableCredit;
        private final int activeOrdersCount;

        public CustomerCreditSummary(BigDecimal totalCreditLimit, BigDecimal usedCredit, 
                                   BigDecimal availableCredit, int activeOrdersCount) {
            this.totalCreditLimit = totalCreditLimit;
            this.usedCredit = usedCredit;
            this.availableCredit = availableCredit;
            this.activeOrdersCount = activeOrdersCount;
        }

        // Getters
        public BigDecimal getTotalCreditLimit() { return totalCreditLimit; }
        public BigDecimal getUsedCredit() { return usedCredit; }
        public BigDecimal getAvailableCredit() { return availableCredit; }
        public int getActiveOrdersCount() { return activeOrdersCount; }
    }
}
