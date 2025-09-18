package com.letsplay.dto;

import lombok.Data;

@Data
public class JwtResponse {
    private String token;
    private String type = "Bearer";
    private UserDto user;

    public JwtResponse(String accessToken, UserDto user) {
        this.token = accessToken;
        this.user = user;
    }

    // @Data generates all getters, setters, toString, equals, hashCode automatically!
}
