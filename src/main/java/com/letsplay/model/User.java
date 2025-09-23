package com.letsplay.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.index.Indexed;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import com.fasterxml.jackson.annotation.JsonIgnore;

import java.time.LocalDateTime;
@Data
@Document(collection = "users")
public class User {
    @Id
    private String id;

    @Size(min = 3, max = 20, message = "Username must be between 3 and 20 characters")
    @Indexed(unique = true)
    private String username;

    @Email(message = "Email should be valid")
    @Indexed(unique = true)
    private String email;

    @Size(min = 6, message = "Password must be at least 6 characters")
    @JsonIgnore
    private String password;

    @Field("role")
    private String role; // "ADMIN" or "USER" - set programmatically, not by user input

    @Field("created_at")
    private LocalDateTime createdAt;
    
    @JsonIgnore
    @Field("updated_at")
    private LocalDateTime updatedAt;

    public User() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    // @Data generates all getters and setters automatically!
}
