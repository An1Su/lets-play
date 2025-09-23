package com.letsplay.dto;

import lombok.Data;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

@Data
public class ProductRequest {
    @Size(min = 2, max = 100, message = "Product name must be between 2 and 100 characters")
    private String name;

    @Size(max = 500, message = "Description cannot exceed 500 characters")
    private String description;

    @Positive(message = "Price must be positive")
    private BigDecimal price;

    // Helper methods for update operations (optional fields)
    public boolean hasName() { return name != null && !name.trim().isEmpty(); }
    public boolean hasDescription() { return description != null; }
    public boolean hasPrice() { return price != null; }
    
    // @Data generates all getters, setters, toString, equals, hashCode automatically!
}
