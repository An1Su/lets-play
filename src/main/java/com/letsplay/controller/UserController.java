package com.letsplay.controller;

import com.letsplay.dto.ApiResponse;
import com.letsplay.util.InputSanitizer;
import com.letsplay.model.User;
import com.letsplay.repository.UserRepository;
import com.letsplay.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserRepository userRepository;
    private final InputSanitizer inputSanitizer;
    private final UserService userService;

    public UserController(UserRepository userRepository, InputSanitizer inputSanitizer, UserService userService) {
        this.userRepository = userRepository;
        this.inputSanitizer = inputSanitizer;
        this.userService = userService;
    }



    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<User>>> getAllUsers() {
        List<User> users = userRepository.findAll();
        return ResponseEntity.ok(ApiResponse.success("Users retrieved successfully", users));
    }


    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> getUserById(@PathVariable String id) {
        // Sanitize input to prevent MongoDB injection
        String sanitizedId = inputSanitizer.sanitizeString(id);
        if (!inputSanitizer.isValidInput(id)) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Invalid user ID input"));
        }
        
        return userRepository.findById(sanitizedId)
            .map(user -> ResponseEntity.ok(ApiResponse.success("User retrieved successfully", user)))
            .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> createUser(@Valid @RequestBody User user) {
        try {
            User savedUser = userService.createUser(user);
            return ResponseEntity.ok(ApiResponse.success("User created successfully", savedUser));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(ApiResponse.error(ex.getMessage()));
        }
    }

    // USER SELF-MANAGEMENT ENDPOINTS
    
    @GetMapping("/me")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<?> getCurrentUser(@AuthenticationPrincipal UserDetails userDetails) {
        try {
            User user = getUserFromUserDetails(userDetails);
            return ResponseEntity.ok(ApiResponse.success("User information retrieved successfully", user));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(ApiResponse.error(ex.getMessage()));
        }
    }

    @PutMapping("/me")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<?> updateCurrentUser(@AuthenticationPrincipal UserDetails userDetails, @RequestBody User userUpdate) {
        try {
            User currentUser = getUserFromUserDetails(userDetails);
            User updatedUser = userService.updateUser(currentUser.getId(), userUpdate, currentUser);
            return ResponseEntity.ok(ApiResponse.success("User updated successfully", updatedUser));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(ApiResponse.error(ex.getMessage()));
        }
    }

    @DeleteMapping("/me")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<?> deleteCurrentUser(@AuthenticationPrincipal UserDetails userDetails) {
        try {
            User currentUser = getUserFromUserDetails(userDetails);
            userService.deleteUser(currentUser.getId(), currentUser);
            return ResponseEntity.ok(ApiResponse.success("User account and all associated products deleted successfully"));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(ApiResponse.error(ex.getMessage()));
        }
    }

    //ADMIN-ONLY ENDPOINTS

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> updateUser(@PathVariable String id, @RequestBody User userDetails, @AuthenticationPrincipal UserDetails userDetailsAuth) {
        // Sanitize input to prevent MongoDB injection
        String sanitizedId = inputSanitizer.sanitizeString(id);
        if (!inputSanitizer.isValidInput(id)) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Invalid user ID input"));
        }
        
        try {
            User currentUser = getUserFromUserDetails(userDetailsAuth);
            User updatedUser = userService.updateUser(sanitizedId, userDetails, currentUser);
            return ResponseEntity.ok(ApiResponse.success("User updated successfully", updatedUser));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(ApiResponse.error(ex.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> deleteUser(@PathVariable String id, @AuthenticationPrincipal UserDetails userDetails) {
        // Sanitize input to prevent MongoDB injection
        String sanitizedId = inputSanitizer.sanitizeString(id);
        if (!inputSanitizer.isValidInput(id)) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Invalid user ID input"));
        }
        
        try {
            User currentUser = getUserFromUserDetails(userDetails);
            userService.deleteUser(sanitizedId, currentUser);
            return ResponseEntity.ok(ApiResponse.success("User and all associated products deleted successfully"));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(ApiResponse.error(ex.getMessage()));
        }
    }


    private User getUserFromUserDetails(UserDetails userDetails) {
        String username = userDetails.getUsername();
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("Authenticated user not found in database"));
    }
}
