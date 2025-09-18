package com.letsplay.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class UserDto {
    private String id;
    private String username;
    private String email;
    private String role;
    private LocalDateTime createdAt;

    // @Data generates all getters, setters, toString, equals, hashCode automatically!
}
