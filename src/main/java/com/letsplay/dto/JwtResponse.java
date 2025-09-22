package com.letsplay.dto;

import com.letsplay.model.User;
import lombok.Data;

@Data
public class JwtResponse {
    private String token;
    private String type = "Bearer";
    private User user;

    public JwtResponse(String accessToken, User user) {
        this.token = accessToken;
        this.user = user;
    }

    // @Data generates all getters, setters, toString, equals, hashCode automatically!
}
