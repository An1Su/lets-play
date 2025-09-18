package com.letsplay.dto;

import lombok.Data;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;

@Data
public class UserUpdateRequest {
    @Size(min = 3, max = 20, message = "Username must be between 3 and 20 characters")
    private String username;

    @Email(message = "Email should be valid")
    @Size(max = 50, message = "Email cannot exceed 50 characters")
    private String email;

    @Size(min = 6, max = 40, message = "Password must be between 6 and 40 characters")
    @Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).*$", 
             message = "Password must contain at least one uppercase letter, one lowercase letter, and one number")
    private String password;

    // Helper methods to check if fields are provided
    public boolean hasUsername() { return username != null && !username.trim().isEmpty(); }
    public boolean hasEmail() { return email != null && !email.trim().isEmpty(); }
    public boolean hasPassword() { return password != null && !password.trim().isEmpty(); }
    
    // @Data generates all getters, setters, toString, equals, hashCode automatically!
}
