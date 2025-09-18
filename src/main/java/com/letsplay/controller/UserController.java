package com.letsplay.controller;

import com.letsplay.dto.ApiResponse;
import com.letsplay.dto.UserDto;
import com.letsplay.util.InputSanitizer;
import com.letsplay.model.User;
import com.letsplay.model.Product;
import com.letsplay.repository.UserRepository;
import com.letsplay.repository.ProductRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final InputSanitizer inputSanitizer;
    private final ProductRepository productRepository;

    public UserController(UserRepository userRepository, PasswordEncoder passwordEncoder, InputSanitizer inputSanitizer, ProductRepository productRepository) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.inputSanitizer = inputSanitizer;
        this.productRepository = productRepository;
    }



    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<UserDto>>> getAllUsers() {
        List<User> users = userRepository.findAll();
        List<UserDto> userDtos = users.stream()
            .map(this::convertToDto)
            .collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.success("Users retrieved successfully", userDtos));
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
            .map(user -> ResponseEntity.ok(ApiResponse.success("User retrieved successfully", convertToDto(user))))
            .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> createUser(@Valid @RequestBody User user) {
        if (userRepository.existsByUsername(user.getUsername())) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Username is already taken!"));
        }

        if (userRepository.existsByEmail(user.getEmail())) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Email is already in use!"));
        }

        // Only admins can set roles - ensure role is provided and valid
        if (user.getRole() == null || user.getRole().isEmpty()) {
            user.setRole("USER"); // Default to USER if not specified
        }
        
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        User savedUser = userRepository.save(user);

        return ResponseEntity.ok(ApiResponse.success("User created successfully", convertToDto(savedUser)));
    }

    // ========== USER SELF-MANAGEMENT ENDPOINTS ==========
    
    @GetMapping("/me")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<?> getCurrentUser(@AuthenticationPrincipal UserDetails userDetails) {
        try {
            User user = getUserFromUserDetails(userDetails);
            return ResponseEntity.ok(ApiResponse.success("User information retrieved successfully", convertToDto(user)));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(ApiResponse.error(ex.getMessage()));
        }
    }

    @PutMapping("/me")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<?> updateCurrentUser(@AuthenticationPrincipal UserDetails userDetails, @RequestBody User userUpdate) {
        try {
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
            
            User currentUser = getUserFromUserDetails(userDetails);
            
            // Check if email is already taken by another user
            if (userUpdate.getEmail() != null && !userUpdate.getEmail().equals(currentUser.getEmail())) {
                if (userRepository.existsByEmail(userUpdate.getEmail())) {
                    return ResponseEntity.badRequest()
                        .body(ApiResponse.error("Email is already in use by another user"));
                }
            }

            // Check if username is already taken by another user
            if (userUpdate.getUsername() != null && !userUpdate.getUsername().equals(currentUser.getUsername())) {
                if (userRepository.existsByUsername(userUpdate.getUsername())) {
                    return ResponseEntity.badRequest()
                        .body(ApiResponse.error("Username is already taken by another user"));
                }
            }

            // Update user fields (ignore role - users cannot change their own role)
            if (userUpdate.getUsername() != null) {
                currentUser.setUsername(userUpdate.getUsername());
            }
            if (userUpdate.getEmail() != null) {
                currentUser.setEmail(userUpdate.getEmail());
            }
            
            // Only update password if provided
            if (userUpdate.getPassword() != null && !userUpdate.getPassword().isEmpty()) {
                currentUser.setPassword(passwordEncoder.encode(userUpdate.getPassword()));
            }
            
            currentUser.setUpdatedAt(LocalDateTime.now());
            userRepository.save(currentUser);
            
            return ResponseEntity.ok(ApiResponse.success("User updated successfully", convertToDto(currentUser)));
            
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(ApiResponse.error(ex.getMessage()));
        }
    }

    @DeleteMapping("/me")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<?> deleteCurrentUser(@AuthenticationPrincipal UserDetails userDetails) {
        try {
            User currentUser = getUserFromUserDetails(userDetails);
            
            // Cascade delete: Delete all user's products first
            List<Product> userProducts = productRepository.findByUserID(currentUser.getId());
            if (!userProducts.isEmpty()) {
                productRepository.deleteAll(userProducts);
            }
            
            // Delete user account
            userRepository.delete(currentUser);
            return ResponseEntity.ok(ApiResponse.success("User account and all associated products deleted successfully"));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(ApiResponse.error(ex.getMessage()));
        }
    }

    // ========== ADMIN-ONLY ENDPOINTS ==========

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> updateUser(@PathVariable String id, @Valid @RequestBody User userDetails) {
        // Sanitize input to prevent MongoDB injection
        String sanitizedId = inputSanitizer.sanitizeString(id);
        if (!inputSanitizer.isValidInput(id)) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Invalid user ID input"));
        }
        
        return userRepository.findById(sanitizedId)
            .map(user -> {
                user.setUsername(userDetails.getUsername());
                user.setEmail(userDetails.getEmail());
                user.setRole(userDetails.getRole());
                user.setUpdatedAt(LocalDateTime.now());

                // Only update password if provided
                if (userDetails.getPassword() != null && !userDetails.getPassword().isEmpty()) {
                    user.setPassword(passwordEncoder.encode(userDetails.getPassword()));
                }

                User savedUser = userRepository.save(user);
                return ResponseEntity.ok(ApiResponse.success("User updated successfully", convertToDto(savedUser)));
            })
            .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> deleteUser(@PathVariable String id) {
        // Sanitize input to prevent MongoDB injection
        String sanitizedId = inputSanitizer.sanitizeString(id);
        if (!inputSanitizer.isValidInput(id)) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Invalid user ID input"));
        }
        
        return userRepository.findById(sanitizedId)
            .map(user -> {
                // 🔄 Cascade delete: Delete all user's products first
                List<Product> userProducts = productRepository.findByUserID(user.getId());
                if (!userProducts.isEmpty()) {
                    productRepository.deleteAll(userProducts);
                }
                
                // Delete user account
                userRepository.delete(user);
                return ResponseEntity.ok(ApiResponse.success("User and all associated products deleted successfully"));
            })
            .orElse(ResponseEntity.notFound().build());
    }

    private UserDto convertToDto(User user) {
        UserDto dto = new UserDto();
        dto.setId(user.getId());
        dto.setUsername(user.getUsername());
        dto.setEmail(user.getEmail());
        dto.setRole(user.getRole());
        dto.setCreatedAt(user.getCreatedAt());
        return dto;
    }

    private User getUserFromUserDetails(UserDetails userDetails) {
        String username = userDetails.getUsername();
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("Authenticated user not found in database"));
    }
}
