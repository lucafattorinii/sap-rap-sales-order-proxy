package com.luca.sales.exception;

/**
 * Exception thrown when a requested resource is not found
 * Used for handling 404 Not Found scenarios in the API
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }

    public ResourceNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}
