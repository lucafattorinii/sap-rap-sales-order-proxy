package com.luca.sales.business;

import com.luca.sales.exception.BusinessRuleException;
import com.luca.sales.exception.ResourceNotFoundException;
import com.luca.sales.mapper.SalesOrderMapper;
import com.luca.sales.model.entity.SalesOrder;
import com.luca.sales.model.projection.SalesOrderView;
import com.luca.sales.repository.SalesOrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * Behavior Pool Implementation - Business Logic Layer
 * Implements all validations, determinations, and actions as defined in SAP RAP
 * This class represents the core business behavior equivalent to ABAP Behavior Pool
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class SalesOrderServiceImpl implements SalesOrderService {

    private final SalesOrderRepository salesOrderRepository;
    private final SalesOrderMapper salesOrderMapper;

    @Override
    public SalesOrderView createSalesOrder(SalesOrder salesOrder) {
        log.info("Creating sales order for customer: {}", salesOrder.getCustomerId());
        
        // Determination: Auto-generate order number
        salesOrder.setOrderNumber(determineOrderNumber());
        
        // Validation: Validate business rules
        validateOrderData(salesOrder);
        
        // Determination: Set initial status
        if (determineApprovalRequired(salesOrder.getTotalAmount(), salesOrder.getCreditLimit())) {
            salesOrder.setStatus(SalesOrder.SalesOrderStatus.SUBMITTED);
        } else {
            salesOrder.setStatus(SalesOrder.SalesOrderStatus.DRAFT);
        }
        
        SalesOrder saved = salesOrderRepository.save(salesOrder);
        log.info("Sales order created with ID: {}", saved.getId());
        
        return salesOrderMapper.toView(saved);
    }

    @Override
    public SalesOrderView updateSalesOrder(UUID id, SalesOrder salesOrder) {
        log.info("Updating sales order: {}", id);
        
        SalesOrder existing = salesOrderRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Sales order not found: " + id));
        
        // Validation: Check if order can be updated
        if (existing.getStatus() == SalesOrder.SalesOrderStatus.APPROVED || 
            existing.getStatus() == SalesOrder.SalesOrderStatus.COMPLETED) {
            throw new BusinessRuleException("Cannot update approved or completed order");
        }
        
        // Update fields
        existing.setCustomerName(salesOrder.getCustomerName());
        existing.setTotalAmount(salesOrder.getTotalAmount());
        existing.setCurrency(salesOrder.getCurrency());
        existing.setCreditLimit(salesOrder.getCreditLimit());
        existing.setNotes(salesOrder.getNotes());
        
        // Validation: Re-validate after update
        validateOrderData(existing);
        
        SalesOrder updated = salesOrderRepository.save(existing);
        return salesOrderMapper.toView(updated);
    }

    @Override
    public void deleteSalesOrder(UUID id) {
        log.info("Deleting sales order: {}", id);
        
        SalesOrder existing = salesOrderRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Sales order not found: " + id));
        
        // Validation: Check if order can be deleted
        if (existing.getStatus() != SalesOrder.SalesOrderStatus.DRAFT) {
            throw new BusinessRuleException("Can only delete draft orders");
        }
        
        salesOrderRepository.delete(existing);
        log.info("Sales order deleted: {}", id);
    }

    @Override
    @Transactional(readOnly = true)
    public SalesOrderView getSalesOrderById(UUID id) {
        SalesOrder salesOrder = salesOrderRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Sales order not found: " + id));
        return salesOrderMapper.toView(salesOrder);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<SalesOrderView> getAllSalesOrders(Pageable pageable) {
        return salesOrderRepository.findAll(pageable)
            .map(salesOrderMapper::toView);
    }

    // ==================== VALIDATIONS ====================

    @Override
    public boolean validateCreditLimit(UUID salesOrderId) {
        log.info("Validating credit limit for order: {}", salesOrderId);
        
        SalesOrder salesOrder = salesOrderRepository.findById(salesOrderId)
            .orElseThrow(() -> new ResourceNotFoundException("Sales order not found: " + salesOrderId));
        
        if (salesOrder.getCreditLimit() == null) {
            log.warn("No credit limit set for customer: {}", salesOrder.getCustomerId());
            return true; // No limit means no validation
        }
        
        boolean isValid = salesOrder.getTotalAmount().compareTo(salesOrder.getCreditLimit()) <= 0;
        
        if (!isValid) {
            log.warn("Credit limit exceeded. Order amount: {}, Credit limit: {}", 
                salesOrder.getTotalAmount(), salesOrder.getCreditLimit());
        }
        
        return isValid;
    }

    @Override
    public void validateOrderData(SalesOrder salesOrder) {
        log.debug("Validating order data for customer: {}", salesOrder.getCustomerId());
        
        if (salesOrder.getCustomerId() == null || salesOrder.getCustomerId().trim().isEmpty()) {
            throw new IllegalArgumentException("Customer ID is required");
        }
        
        if (salesOrder.getCustomerName() == null || salesOrder.getCustomerName().trim().isEmpty()) {
            throw new IllegalArgumentException("Customer name is required");
        }
        
        if (salesOrder.getTotalAmount() == null || salesOrder.getTotalAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Total amount must be greater than zero");
        }
        
        if (salesOrder.getCurrency() == null || salesOrder.getCurrency().trim().isEmpty()) {
            throw new IllegalArgumentException("Currency is required");
        }
        
        log.debug("Order data validation passed");
    }

    // ==================== DETERMINATIONS ====================

    @Override
    public BigDecimal calculateTaxAmount(BigDecimal netAmount, String taxCode) {
        log.debug("Calculating tax for amount: {} with tax code: {}", netAmount, taxCode);
        
        BigDecimal taxRate = switch (taxCode.toUpperCase()) {
            case "STANDARD" -> BigDecimal.valueOf(0.21); // 21%
            case "REDUCED" -> BigDecimal.valueOf(0.10);   // 10%
            case "EXEMPT" -> BigDecimal.ZERO;            // 0%
            default -> BigDecimal.valueOf(0.21);          // Default 21%
        };
        
        return netAmount.multiply(taxRate).setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public boolean determineApprovalRequired(BigDecimal amount, BigDecimal creditLimit) {
        if (creditLimit == null) {
            return amount.compareTo(BigDecimal.valueOf(10000)) > 0; // Default threshold
        }
        
        // Approval required if order exceeds 80% of credit limit
        BigDecimal threshold = creditLimit.multiply(BigDecimal.valueOf(0.8));
        return amount.compareTo(threshold) > 0;
    }

    @Override
    public String determineOrderNumber() {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        return "SO-" + timestamp + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    // ==================== ACTIONS ====================

    @Override
    public SalesOrderView approveOrder(UUID salesOrderId, String approvedBy) {
        log.info("Approving sales order: {} by: {}", salesOrderId, approvedBy);
        
        SalesOrder salesOrder = salesOrderRepository.findById(salesOrderId)
            .orElseThrow(() -> new ResourceNotFoundException("Sales order not found: " + salesOrderId));
        
        // Validation: Check current status
        if (salesOrder.getStatus() != SalesOrder.SalesOrderStatus.SUBMITTED) {
            throw new BusinessRuleException("Only submitted orders can be approved");
        }
        
        // Validation: Check credit limit before approval
        if (!validateCreditLimit(salesOrderId)) {
            throw new BusinessRuleException("Cannot approve order: Credit limit exceeded");
        }
        
        // Action: Update status and approval details
        salesOrder.setStatus(SalesOrder.SalesOrderStatus.APPROVED);
        salesOrder.setApprovedBy(approvedBy);
        salesOrder.setApprovalDate(LocalDateTime.now());
        
        SalesOrder updated = salesOrderRepository.save(salesOrder);
        log.info("Sales order approved: {}", salesOrderId);
        
        return salesOrderMapper.toView(updated);
    }

    @Override
    public SalesOrderView rejectOrder(UUID salesOrderId, String reason) {
        log.info("Rejecting sales order: {} with reason: {}", salesOrderId, reason);
        
        SalesOrder salesOrder = salesOrderRepository.findById(salesOrderId)
            .orElseThrow(() -> new ResourceNotFoundException("Sales order not found: " + salesOrderId));
        
        if (salesOrder.getStatus() != SalesOrder.SalesOrderStatus.SUBMITTED) {
            throw new BusinessRuleException("Only submitted orders can be rejected");
        }
        
        salesOrder.setStatus(SalesOrder.SalesOrderStatus.REJECTED);
        salesOrder.setNotes(reason);
        
        SalesOrder updated = salesOrderRepository.save(salesOrder);
        log.info("Sales order rejected: {}", salesOrderId);
        
        return salesOrderMapper.toView(updated);
    }

    @Override
    public SalesOrderView submitOrder(UUID salesOrderId) {
        log.info("Submitting sales order: {}", salesOrderId);
        
        SalesOrder salesOrder = salesOrderRepository.findById(salesOrderId)
            .orElseThrow(() -> new ResourceNotFoundException("Sales order not found: " + salesOrderId));
        
        if (salesOrder.getStatus() != SalesOrder.SalesOrderStatus.DRAFT) {
            throw new BusinessRuleException("Only draft orders can be submitted");
        }
        
        salesOrder.setStatus(SalesOrder.SalesOrderStatus.SUBMITTED);
        
        SalesOrder updated = salesOrderRepository.save(salesOrder);
        log.info("Sales order submitted: {}", salesOrderId);
        
        return salesOrderMapper.toView(updated);
    }

    @Override
    public SalesOrderView completeOrder(UUID salesOrderId) {
        log.info("Completing sales order: {}", salesOrderId);
        
        SalesOrder salesOrder = salesOrderRepository.findById(salesOrderId)
            .orElseThrow(() -> new ResourceNotFoundException("Sales order not found: " + salesOrderId));
        
        if (salesOrder.getStatus() != SalesOrder.SalesOrderStatus.APPROVED) {
            throw new BusinessRuleException("Only approved orders can be completed");
        }
        
        salesOrder.setStatus(SalesOrder.SalesOrderStatus.COMPLETED);
        
        SalesOrder updated = salesOrderRepository.save(salesOrder);
        log.info("Sales order completed: {}", salesOrderId);
        
        return salesOrderMapper.toView(updated);
    }

    // ==================== BUSINESS OPERATIONS ====================

    @Override
    @Transactional(readOnly = true)
    public boolean checkCreditAvailability(String customerId, BigDecimal orderAmount) {
        log.debug("Checking credit availability for customer: {}, amount: {}", customerId, orderAmount);
        
        BigDecimal totalUsed = salesOrderRepository.findByCustomerIdAndStatusIn(
            customerId, 
            java.util.List.of(SalesOrder.SalesOrderStatus.APPROVED, SalesOrder.SalesOrderStatus.SUBMITTED)
        ).stream()
        .map(SalesOrder::getTotalAmount)
        .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        BigDecimal creditLimit = salesOrderRepository.findTopByCustomerIdOrderByCreatedAtDesc(customerId)
            .map(SalesOrder::getCreditLimit)
            .orElse(BigDecimal.valueOf(50000)); // Default limit
        
        BigDecimal available = creditLimit.subtract(totalUsed);
        return orderAmount.compareTo(available) <= 0;
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerCreditSummary getCustomerCreditSummary(String customerId) {
        log.debug("Getting credit summary for customer: {}", customerId);
        
        java.util.List<SalesOrder> activeOrders = salesOrderRepository.findByCustomerIdAndStatusIn(
            customerId,
            java.util.List.of(SalesOrder.SalesOrderStatus.APPROVED, SalesOrder.SalesOrderStatus.SUBMITTED)
        );
        
        BigDecimal usedCredit = activeOrders.stream()
            .map(SalesOrder::getTotalAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        BigDecimal totalCreditLimit = salesOrderRepository.findTopByCustomerIdOrderByCreatedAtDesc(customerId)
            .map(SalesOrder::getCreditLimit)
            .orElse(BigDecimal.valueOf(50000));
        
        BigDecimal availableCredit = totalCreditLimit.subtract(usedCredit);
        
        return new CustomerCreditSummary(totalCreditLimit, usedCredit, availableCredit, activeOrders.size());
    }
}
