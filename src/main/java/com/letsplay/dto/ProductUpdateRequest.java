package com.letsplay.dto;

import lombok.Data;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

@Data
public class ProductUpdateRequest {
    @Size(min = 2, max = 100, message = "Product name must be between 2 and 100 characters")
    private String name;

    @Size(max = 500, message = "Description cannot exceed 500 characters")
    private String description;

    private BigDecimal price;

    // Helper methods to check if fields are provided
    public boolean hasName() { return name != null && !name.trim().isEmpty(); }
    public boolean hasDescription() { return description != null; }
    public boolean hasPrice() { return price != null; }
    
    // @Data generates all getters, setters, toString, equals, hashCode automatically!
}
