package com.letsplay.controller;

import com.letsplay.dto.LoginRequest;
import com.letsplay.dto.SignupRequest;
import com.letsplay.model.User;
import com.letsplay.security.JwtUtils;
import com.letsplay.security.UserDetailsImpl;
import com.letsplay.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.annotation.security.PermitAll;

//Marks this class as a REST controller. All methods return JSON responses.
@RestController

//Sets the base path for all endpoints in this controller.
@RequestMapping("/api/auth")
public class AuthController {


    private final AuthenticationManager authenticationManager;
    private final UserService userService;
    private final JwtUtils jwtUtils;

    public AuthController(
            AuthenticationManager authenticationManager,
            JwtUtils jwtUtils,
            UserService userService
    ) {
        this.authenticationManager = authenticationManager;
        this.jwtUtils = jwtUtils;
        this.userService = userService;
    }



    @PostMapping("/signin")
    @PermitAll
    public ResponseEntity<String> authenticateUser(@Valid @RequestBody LoginRequest loginRequest, HttpServletResponse response) {
        Authentication authentication = authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(loginRequest.getUsername(), loginRequest.getPassword()));

        SecurityContextHolder.getContext().setAuthentication(authentication);
        UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();
        String jwt = jwtUtils.generateJwtToken(userDetails.getId());
        Cookie cookie = JwtUtils.createJwtCookie(jwt, 24 * 60 * 60);
        response.addCookie(cookie);

        return ResponseEntity.ok("User with username: " + userDetails.getUsername() + " successfully logged in");
    }

    @PostMapping("/signup")
    @PermitAll
    public ResponseEntity<String> registerUser(@Valid @RequestBody SignupRequest signupRequest, HttpServletResponse response) {
        User user = signupRequest.toEntity();
        User savedUser = userService.registerUser(user);

        // Auto-login after registration
        String jwt = jwtUtils.generateJwtToken(savedUser.getId());
        Cookie cookie = JwtUtils.createJwtCookie(jwt, 24 * 60 * 60);
        response.addCookie(cookie);

        return ResponseEntity.ok("User with email: " + savedUser.getEmail() + " successfully registered and logged in");
    }

    @PostMapping("/logout")
    @PermitAll
    public ResponseEntity<String> logout(HttpServletResponse response) {
        Cookie cookie = JwtUtils.createJwtCookie(null, 0);
        response.addCookie(cookie);
        return ResponseEntity.ok("Logout successful");
    }


}
