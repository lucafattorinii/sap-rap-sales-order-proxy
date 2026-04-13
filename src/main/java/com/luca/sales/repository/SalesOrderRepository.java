package com.luca.sales.repository;

import com.luca.sales.model.entity.SalesOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository Interface - Data Access Layer
 * Provides database operations for SalesOrder entity
 * Maintains clean architecture by separating data access from business logic
 */
@Repository
public interface SalesOrderRepository extends JpaRepository<SalesOrder, UUID> {

    /**
     * Find sales orders by customer ID and specific statuses
     * Used for credit calculations and business operations
     */
    List<SalesOrder> findByCustomerIdAndStatusIn(String customerId, List<SalesOrder.SalesOrderStatus> statuses);

    /**
     * Find the most recent sales order for a customer
     * Used to get customer's credit limit information
     */
    Optional<SalesOrder> findTopByCustomerIdOrderByCreatedAtDesc(String customerId);

    /**
     * Find sales orders by order number
     * Business key lookup
     */
    Optional<SalesOrder> findByOrderNumber(String orderNumber);

    /**
     * Find sales orders by status
     * For reporting and dashboard queries
     */
    List<SalesOrder> findByStatus(SalesOrder.SalesOrderStatus status);

    /**
     * Count sales orders by customer and status
     * For business analytics
     */
    @Query("SELECT COUNT(so) FROM SalesOrder so WHERE so.customerId = :customerId AND so.status = :status")
    long countByCustomerIdAndStatus(@Param("customerId") String customerId, @Param("status") SalesOrder.SalesOrderStatus status);

    /**
     * Calculate total amount by customer and status
     * For credit calculations
     */
    @Query("SELECT COALESCE(SUM(so.totalAmount), 0) FROM SalesOrder so WHERE so.customerId = :customerId AND so.status IN :statuses")
    java.math.BigDecimal sumTotalAmountByCustomerIdAndStatusIn(@Param("customerId") String customerId, @Param("statuses") List<SalesOrder.SalesOrderStatus> statuses);

    /**
     * Find sales orders requiring approval
     * Business rule: orders exceeding 80% of credit limit
     */
    @Query("SELECT so FROM SalesOrder so WHERE so.status = 'SUBMITTED' AND so.totalAmount > so.creditLimit * 0.8")
    List<SalesOrder> findOrdersRequiringApproval();

    /**
     * Check if customer has exceeded credit limit
     * Validation query for business rules
     */
    @Query("SELECT CASE WHEN COUNT(so) > 0 THEN true ELSE false END FROM SalesOrder so WHERE so.customerId = :customerId AND so.status IN ('APPROVED', 'SUBMITTED') AND so.totalAmount > COALESCE(so.creditLimit, 0)")
    boolean hasCustomerExceededCreditLimit(@Param("customerId") String customerId);
}
