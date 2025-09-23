package com.letsplay.service;

import com.letsplay.security.JwtUtils;
import com.letsplay.security.UserDetailsImpl;
import jakarta.servlet.http.Cookie;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    private final JwtUtils jwtUtils;

    public JwtService(JwtUtils jwtUtils) {
        this.jwtUtils = jwtUtils;
    }

    // Extract user ID (subject) from token
    public String extractUserId(String token) {
        return jwtUtils.getUserIdFromJwtToken(token);
    }

    // Generate JWT for a user
    public String generateToken(UserDetails userDetails) {
        if (userDetails instanceof UserDetailsImpl) {
            return jwtUtils.generateJwtToken(((UserDetailsImpl) userDetails).getId());
        }
        throw new IllegalArgumentException("UserDetails must be an instance of UserDetailsImpl");
    }

    // Validate token
    public boolean isTokenValid(String token, UserDetails userDetails) {
        if (userDetails instanceof UserDetailsImpl) {
            return jwtUtils.validateJwtToken(token) && 
                   extractUserId(token).equals(((UserDetailsImpl) userDetails).getId());
        }
        return false;
    }


    public static Cookie createCookie(String jwtToken, int maxAge) {
        Cookie cookie = new Cookie("jwt-token", jwtToken);
        cookie.setHttpOnly(true);
        cookie.setSecure(true);
        cookie.setPath("/");
        cookie.setMaxAge(maxAge);
        return cookie;
    }
}
