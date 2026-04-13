package com.luca.sales.mapper;

import com.luca.sales.model.entity.SalesOrder;
import com.luca.sales.model.projection.SalesOrderView;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.Named;

import java.util.List;

/**
 * MapStruct Mapper for Sales Order entities and projections
 * Implements the mapping layer between database entities and CDS view projections
 * This mapper follows SAP RAP patterns where CDS views transform database table data
 */
@Mapper(componentModel = "spring")
public interface SalesOrderMapper {

    /**
     * Maps SalesOrder entity to SalesOrderView projection
     * This represents the transformation from database table to CDS view
     * 
     * @param entity the database entity
     * @return the CDS view projection
     */
    @Mapping(target = "availableCredit", source = "entity", qualifiedByName = "calculateAvailableCredit")
    @Mapping(target = "requiresApproval", source = "entity", qualifiedByName = "determineApprovalRequired")
    @Mapping(target = "creditExceeded", source = "entity", qualifiedByName = "determineCreditExceeded")
    @Mapping(target = "statusDescription", source = "status.description")
    @Mapping(target = "daysSinceCreation", source = "entity", qualifiedByName = "calculateDaysSinceCreation")
    SalesOrderView toView(SalesOrder entity);

    /**
     * Maps SalesOrderView projection to SalesOrder entity
     * This represents the transformation from CDS view back to database table
     * 
     * @param view the CDS view projection
     * @return the database entity
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "orderNumber", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "version", ignore = true)
    SalesOrder toEntity(SalesOrderView view);

    /**
     * Updates existing SalesOrder entity from SalesOrderView projection
     * Used for update operations while preserving system-managed fields
     * 
     * @param view the source projection
     * @param entity the target entity to update
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "orderNumber", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "version", ignore = true)
    void updateEntityFromView(SalesOrderView view, @MappingTarget SalesOrder entity);

    /**
     * Maps list of SalesOrder entities to list of SalesOrderView projections
     * 
     * @param entities list of database entities
     * @return list of CDS view projections
     */
    List<SalesOrderView> toViewList(List<SalesOrder> entities);

    /**
     * Maps list of SalesOrderView projections to list of SalesOrder entities
     * 
     * @param views list of CDS view projections
     * @return list of database entities
     */
    List<SalesOrder> toEntityList(List<SalesOrderView> views);

    // Custom mapping methods for calculated fields (CDS-like behavior)

    /**
     * Calculates available credit based on credit limit and total amount
     * This represents a CDS calculated field
     * 
     * @param entity the sales order entity
     * @return available credit amount
     */
    @Named("calculateAvailableCredit")
    default BigDecimal calculateAvailableCredit(SalesOrder entity) {
        if (entity.getCreditLimit() == null) {
            return BigDecimal.ZERO;
        }
        return entity.getCreditLimit().subtract(entity.getTotalAmount());
    }

    /**
     * Determines if approval is required based on amount and credit limit
     * This represents a CDS calculated field with business logic
     * 
     * @param entity the sales order entity
     * @return true if approval is required
     */
    @Named("determineApprovalRequired")
    default boolean determineApprovalRequired(SalesOrder entity) {
        if (entity.getCreditLimit() == null) {
            return entity.getTotalAmount().compareTo(BigDecimal.valueOf(10000)) > 0;
        }
        BigDecimal threshold = entity.getCreditLimit().multiply(BigDecimal.valueOf(0.8));
        return entity.getTotalAmount().compareTo(threshold) > 0;
    }

    /**
     * Determines if credit limit is exceeded
     * This represents a CDS calculated field for validation
     * 
     * @param entity the sales order entity
     * @return true if credit is exceeded
     */
    @Named("determineCreditExceeded")
    default boolean determineCreditExceeded(SalesOrder entity) {
        if (entity.getCreditLimit() == null) {
            return false;
        }
        return entity.getTotalAmount().compareTo(entity.getCreditLimit()) > 0;
    }

    /**
     * Calculates days since creation
     * This represents a CDS calculated field with time-based logic
     * 
     * @param entity the sales order entity
     * @return days since creation
     */
    @Named("calculateDaysSinceCreation")
    default Integer calculateDaysSinceCreation(SalesOrder entity) {
        if (entity.getCreatedAt() == null) {
            return 0;
        }
        return (int) java.time.temporal.ChronoUnit.DAYS.between(entity.getCreatedAt(), java.time.LocalDateTime.now());
    }
}
