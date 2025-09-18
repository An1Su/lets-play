package com.letsplay.controller;

import com.letsplay.dto.ApiResponse;
import com.letsplay.dto.LoginRequest;
import com.letsplay.dto.SignupRequest;
import com.letsplay.model.User;
import com.letsplay.repository.UserRepository;
import com.letsplay.security.JwtUtils;
import com.letsplay.security.UserDetailsImpl;
import com.letsplay.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

//Marks this class as a REST controller. All methods return JSON responses.
@RestController

//Sets the base path for all endpoints in this controller.
@RequestMapping("/api/auth")
public class AuthController {


    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private UserService userService;
    private final JwtUtils jwtUtils;
    private final PasswordEncoder passwordEncoder;

    public AuthController(
            AuthenticationManager authenticationManager,
            UserRepository userRepository,
            PasswordEncoder encoder,
            JwtUtils jwtUtils,
            UserService userService
    ) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.passwordEncoder = encoder;
        this.jwtUtils = jwtUtils;
        this.userService = userService;
    }



    @PostMapping("/signin")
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
    public ResponseEntity<String> logout(HttpServletResponse response) {
        Cookie cookie = JwtUtils.createJwtCookie(null, 0);
        response.addCookie(cookie);
        return ResponseEntity.ok("Logout successful");
    }

    @PostMapping("/update")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<?> updateUser(@AuthenticationPrincipal UserDetails userDetails, @RequestBody User userUpdate) {
        try {
            // Get current user from authentication
            String currentUsername = userDetails.getUsername();
            User user = userRepository.findByUsername(currentUsername)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

            // Custom validation for provided fields only
            if (userUpdate.getUsername() != null && (userUpdate.getUsername().length() < 3 || userUpdate.getUsername().length() > 20)) {
                return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Username must be between 3 and 20 characters"));
            }
            
            if (userUpdate.getEmail() != null && (!userUpdate.getEmail().contains("@") || userUpdate.getEmail().length() > 50)) {
                return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Email should be valid and cannot exceed 50 characters"));
            }
            
            if (userUpdate.getPassword() != null && !userUpdate.getPassword().isEmpty() && 
                (userUpdate.getPassword().length() < 6 || userUpdate.getPassword().length() > 40)) {
                return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Password must be between 6 and 40 characters"));
            }
            
            if (userUpdate.getPassword() != null && !userUpdate.getPassword().isEmpty() && 
                !userUpdate.getPassword().matches("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).*$")) {
                return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Password must contain at least one uppercase letter, one lowercase letter, and one number"));
            }

            // Check if email is already taken by another user
            if (userUpdate.getEmail() != null && !userUpdate.getEmail().equals(user.getEmail())) {
                if (userRepository.existsByEmail(userUpdate.getEmail())) {
                    return ResponseEntity.badRequest()
                        .body(ApiResponse.error("Email is already in use by another user"));
                }
            }

            // Check if username is already taken by another user
            if (userUpdate.getUsername() != null && !userUpdate.getUsername().equals(user.getUsername())) {
                if (userRepository.existsByUsername(userUpdate.getUsername())) {
                    return ResponseEntity.badRequest()
                        .body(ApiResponse.error("Username is already taken by another user"));
                }
            }

            // Only update fields that are provided
            if (userUpdate.getEmail() != null) {
                user.setEmail(userUpdate.getEmail());
            }
            if (userUpdate.getUsername() != null) {
                user.setUsername(userUpdate.getUsername());
            }
            if (userUpdate.getPassword() != null && !userUpdate.getPassword().isEmpty()) {
                user.setPassword(passwordEncoder.encode(userUpdate.getPassword()));
            }
            
            user.setUpdatedAt(java.time.LocalDateTime.now());
            userRepository.save(user);

            return ResponseEntity.ok(ApiResponse.success("User updated successfully"));

        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest()
                .body(ApiResponse.error(ex.getMessage()));
        } catch (Exception ex) {
            throw new RuntimeException("Failed to update user: " + ex.getMessage(), ex);
        }
    }

    @PutMapping("/admin/update/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> updateUserByAdmin(@PathVariable String userId, @RequestBody User userUpdate) {
        try {
            // Get user by ID
            User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

            // Custom validation for provided fields only
            if (userUpdate.getUsername() != null && (userUpdate.getUsername().length() < 3 || userUpdate.getUsername().length() > 20)) {
                return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Username must be between 3 and 20 characters"));
            }
            
            if (userUpdate.getEmail() != null && (!userUpdate.getEmail().contains("@") || userUpdate.getEmail().length() > 50)) {
                return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Email should be valid and cannot exceed 50 characters"));
            }
            
            if (userUpdate.getPassword() != null && !userUpdate.getPassword().isEmpty() && 
                (userUpdate.getPassword().length() < 6 || userUpdate.getPassword().length() > 40)) {
                return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Password must be between 6 and 40 characters"));
            }
            
            if (userUpdate.getPassword() != null && !userUpdate.getPassword().isEmpty() && 
                !userUpdate.getPassword().matches("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).*$")) {
                return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Password must contain at least one uppercase letter, one lowercase letter, and one number"));
            }

            // Check if email is already taken by another user
            if (userUpdate.getEmail() != null && !userUpdate.getEmail().equals(user.getEmail())) {
                if (userRepository.existsByEmail(userUpdate.getEmail())) {
                    return ResponseEntity.badRequest()
                        .body(ApiResponse.error("Email is already in use by another user"));
                }
            }

            // Check if username is already taken by another user
            if (userUpdate.getUsername() != null && !userUpdate.getUsername().equals(user.getUsername())) {
                if (userRepository.existsByUsername(userUpdate.getUsername())) {
                    return ResponseEntity.badRequest()
                        .body(ApiResponse.error("Username is already taken by another user"));
                }
            }

            // Only update fields that are provided
            if (userUpdate.getEmail() != null) {
                user.setEmail(userUpdate.getEmail());
            }
            if (userUpdate.getUsername() != null) {
                user.setUsername(userUpdate.getUsername());
            }
            if (userUpdate.getPassword() != null && !userUpdate.getPassword().isEmpty()) {
                user.setPassword(passwordEncoder.encode(userUpdate.getPassword()));
            }
            
            user.setUpdatedAt(java.time.LocalDateTime.now());
            userRepository.save(user);

            return ResponseEntity.ok(ApiResponse.success("User updated successfully by admin"));

        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest()
                .body(ApiResponse.error(ex.getMessage()));
        } catch (Exception ex) {
            throw new RuntimeException("Failed to update user: " + ex.getMessage(), ex);
        }
    }
}
