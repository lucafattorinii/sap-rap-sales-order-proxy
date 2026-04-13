package com.luca.sales.exception;

/**
 * Exception thrown when a business rule is violated
 * Used for handling business logic validation failures
 * Similar to SAP RAP validation exceptions
 */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }

    public BusinessRuleException(String message, Throwable cause) {
        super(message, cause);
    }
}
