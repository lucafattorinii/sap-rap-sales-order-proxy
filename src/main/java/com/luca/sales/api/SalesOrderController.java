package com.luca.sales.api;

import com.luca.sales.business.SalesOrderService;
import com.luca.sales.model.entity.SalesOrder;
import com.luca.sales.model.projection.SalesOrderView;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.UUID;

/**
 * Service Binding - REST API Layer
 * Equivalent to SAP Service Binding in RAP architecture
 * Exposes OData-compatible REST endpoints for Sales Order management
 * Follows RESTful conventions and SAP naming patterns
 */
@RestController
@RequestMapping("/api/v1/sales-orders")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = "*")
public class SalesOrderController {

    private final SalesOrderService salesOrderService;

    // ==================== STANDARD CRUD OPERATIONS ====================

    /**
     * Create Sales Order - POST /api/v1/sales-orders
     * Equivalent to OData CREATE operation
     */
    @PostMapping
    public ResponseEntity<SalesOrderView> createSalesOrder(@Valid @RequestBody SalesOrder salesOrder) {
        log.info("REST API: Creating sales order for customer: {}", salesOrder.getCustomerId());
        SalesOrderView created = salesOrderService.createSalesOrder(salesOrder);
        return ResponseEntity.status(201).body(created);
    }

    /**
     * Get Sales Order by ID - GET /api/v1/sales-orders/{id}
     * Equivalent to OData READ operation
     */
    @GetMapping("/{id}")
    public ResponseEntity<SalesOrderView> getSalesOrder(@PathVariable UUID id) {
        log.info("REST API: Getting sales order: {}", id);
        SalesOrderView salesOrder = salesOrderService.getSalesOrderById(id);
        return ResponseEntity.ok(salesOrder);
    }

    /**
     * Update Sales Order - PUT /api/v1/sales-orders/{id}
     * Equivalent to OData UPDATE operation
     */
    @PutMapping("/{id}")
    public ResponseEntity<SalesOrderView> updateSalesOrder(@PathVariable UUID id, 
                                                           @Valid @RequestBody SalesOrder salesOrder) {
        log.info("REST API: Updating sales order: {}", id);
        SalesOrderView updated = salesOrderService.updateSalesOrder(id, salesOrder);
        return ResponseEntity.ok(updated);
    }

    /**
     * Delete Sales Order - DELETE /api/v1/sales-orders/{id}
     * Equivalent to OData DELETE operation
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteSalesOrder(@PathVariable UUID id) {
        log.info("REST API: Deleting sales order: {}", id);
        salesOrderService.deleteSalesOrder(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Get All Sales Orders - GET /api/v1/sales-orders
     * Equivalent to OData GET operation with pagination
     * Supports OData-like query parameters: $page, $size, $sort
     */
    @GetMapping
    public ResponseEntity<Page<SalesOrderView>> getAllSalesOrders(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        
        log.info("REST API: Getting all sales orders - page: {}, size: {}", page, size);
        
        Sort.Direction direction = sortDir.equalsIgnoreCase("desc") ? Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortBy));
        
        Page<SalesOrderView> salesOrders = salesOrderService.getAllSalesOrders(pageable);
        return ResponseEntity.ok(salesOrders);
    }

    // ==================== VALIDATION ENDPOINTS ====================

    /**
     * Validate Credit Limit - POST /api/v1/sales-orders/{id}/validate-credit
     * Exposes validation behavior as REST endpoint
     */
    @PostMapping("/{id}/validate-credit")
    public ResponseEntity<CreditValidationResult> validateCreditLimit(@PathVariable UUID id) {
        log.info("REST API: Validating credit limit for order: {}", id);
        
        boolean isValid = salesOrderService.validateCreditLimit(id);
        CreditValidationResult result = new CreditValidationResult(isValid, id);
        
        return ResponseEntity.ok(result);
    }

    // ==================== ACTION ENDPOINTS ====================

    /**
     * Approve Order - POST /api/v1/sales-orders/{id}/approve
     * Exposes SAP RAP action as REST endpoint
     * Body: {"approvedBy": "username"}
     */
    @PostMapping("/{id}/approve")
    public ResponseEntity<SalesOrderView> approveOrder(@PathVariable UUID id, 
                                                       @RequestBody ApprovalRequest request) {
        log.info("REST API: Approving sales order: {} by: {}", id, request.getApprovedBy());
        SalesOrderView approved = salesOrderService.approveOrder(id, request.getApprovedBy());
        return ResponseEntity.ok(approved);
    }

    /**
     * Reject Order - POST /api/v1/sales-orders/{id}/reject
     * Exposes SAP RAP action as REST endpoint
     * Body: {"reason": "rejection reason"}
     */
    @PostMapping("/{id}/reject")
    public ResponseEntity<SalesOrderView> rejectOrder(@PathVariable UUID id, 
                                                      @RequestBody RejectionRequest request) {
        log.info("REST API: Rejecting sales order: {} with reason: {}", id, request.getReason());
        SalesOrderView rejected = salesOrderService.rejectOrder(id, request.getReason());
        return ResponseEntity.ok(rejected);
    }

    /**
     * Submit Order - POST /api/v1/sales-orders/{id}/submit
     * Exposes SAP RAP action as REST endpoint
     */
    @PostMapping("/{id}/submit")
    public ResponseEntity<SalesOrderView> submitOrder(@PathVariable UUID id) {
        log.info("REST API: Submitting sales order: {}", id);
        SalesOrderView submitted = salesOrderService.submitOrder(id);
        return ResponseEntity.ok(submitted);
    }

    /**
     * Complete Order - POST /api/v1/sales-orders/{id}/complete
     * Exposes SAP RAP action as REST endpoint
     */
    @PostMapping("/{id}/complete")
    public ResponseEntity<SalesOrderView> completeOrder(@PathVariable UUID id) {
        log.info("REST API: Completing sales order: {}", id);
        SalesOrderView completed = salesOrderService.completeOrder(id);
        return ResponseEntity.ok(completed);
    }

    // ==================== BUSINESS OPERATION ENDPOINTS ====================

    /**
     * Check Credit Availability - GET /api/v1/sales-orders/credit-check?customerId={id}&amount={amount}
     * Business operation for credit validation
     */
    @GetMapping("/credit-check")
    public ResponseEntity<CreditCheckResult> checkCreditAvailability(
            @RequestParam String customerId,
            @RequestParam java.math.BigDecimal amount) {
        log.info("REST API: Checking credit availability for customer: {}, amount: {}", customerId, amount);
        
        boolean available = salesOrderService.checkCreditAvailability(customerId, amount);
        CreditCheckResult result = new CreditCheckResult(customerId, amount, available);
        
        return ResponseEntity.ok(result);
    }

    /**
     * Get Customer Credit Summary - GET /api/v1/sales-orders/credit-summary/{customerId}
     * Business operation for credit reporting
     */
    @GetMapping("/credit-summary/{customerId}")
    public ResponseEntity<SalesOrderService.CustomerCreditSummary> getCustomerCreditSummary(
            @PathVariable String customerId) {
        log.info("REST API: Getting credit summary for customer: {}", customerId);
        
        SalesOrderService.CustomerCreditSummary summary = salesOrderService.getCustomerCreditSummary(customerId);
        return ResponseEntity.ok(summary);
    }

    // ==================== ODATA-LIKE FILTERING ENDPOINTS ====================

    /**
     * Get Sales Orders by Status - GET /api/v1/sales-orders/by-status?status={status}
     * OData-like filtering endpoint
     */
    @GetMapping("/by-status")
    public ResponseEntity<Page<SalesOrderView>> getSalesOrdersByStatus(
            @RequestParam SalesOrder.SalesOrderStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        
        log.info("REST API: Getting sales orders by status: {}", status);
        
        // This would require additional repository method, simplified for demo
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<SalesOrderView> allOrders = salesOrderService.getAllSalesOrders(pageable);
        
        Page<SalesOrderView> filteredOrders = allOrders.filter(order -> order.getStatus() == status);
        
        return ResponseEntity.ok(filteredOrders);
    }

    // ==================== DTO CLASSES ====================

    /**
     * DTO for approval requests
     */
    public static class ApprovalRequest {
        private String approvedBy;

        public ApprovalRequest() {}

        public ApprovalRequest(String approvedBy) {
            this.approvedBy = approvedBy;
        }

        public String getApprovedBy() { return approvedBy; }
        public void setApprovedBy(String approvedBy) { this.approvedBy = approvedBy; }
    }

    /**
     * DTO for rejection requests
     */
    public static class RejectionRequest {
        private String reason;

        public RejectionRequest() {}

        public RejectionRequest(String reason) {
            this.reason = reason;
        }

        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }

    /**
     * DTO for credit validation results
     */
    public static class CreditValidationResult {
        private final boolean valid;
        private final UUID salesOrderId;
        private final String message;

        public CreditValidationResult(boolean valid, UUID salesOrderId) {
            this.valid = valid;
            this.salesOrderId = salesOrderId;
            this.message = valid ? "Credit limit validation passed" : "Credit limit exceeded";
        }

        public boolean isValid() { return valid; }
        public UUID getSalesOrderId() { return salesOrderId; }
        public String getMessage() { return message; }
    }

    /**
     * DTO for credit check results
     */
    public static class CreditCheckResult {
        private final String customerId;
        private final java.math.BigDecimal requestedAmount;
        private final boolean available;
        private final String message;

        public CreditCheckResult(String customerId, java.math.BigDecimal requestedAmount, boolean available) {
            this.customerId = customerId;
            this.requestedAmount = requestedAmount;
            this.available = available;
            this.message = available ? "Credit available" : "Insufficient credit";
        }

        public String getCustomerId() { return customerId; }
        public java.math.BigDecimal getRequestedAmount() { return requestedAmount; }
        public boolean isAvailable() { return available; }
        public String getMessage() { return message; }
    }
}
