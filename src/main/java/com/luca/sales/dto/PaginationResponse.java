package com.luca.sales.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Standard Pagination Response DTO for API responses
 * Provides consistent pagination metadata across all list endpoints
 * Follows Spring Data pagination standards
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaginationResponse<T> {
    
    private List<T> content;
    
    private int totalPages;
    
    private long totalElements;
    
    private int size;
    
    private int number;
    
    private boolean first;
    
    private boolean last;
    
    private boolean empty;
}
