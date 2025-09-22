package com.letsplay.service;

import com.letsplay.model.User;
import com.letsplay.model.Product;
import com.letsplay.repository.UserRepository;
import com.letsplay.repository.ProductRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class UserService implements UserDetailsService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ProductRepository productRepository;

    @Autowired
    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder, ProductRepository productRepository) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.productRepository = productRepository;
    }

    public User registerUser(User user) {
        if (userRepository.existsByUsername(user.getUsername())) {
            throw new IllegalArgumentException("Username is already taken!");
        }

        if (userRepository.existsByEmail(user.getEmail())) {
            throw new IllegalArgumentException("Email is already in use!");
        }

        // Create new user account - role is ALWAYS set to USER
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setRole("USER");
        return userRepository.save(user);
    }

    @Override
    public org.springframework.security.core.userdetails.UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with username: " + username));
        return com.letsplay.security.UserDetailsImpl.build(user);
    }

    public org.springframework.security.core.userdetails.UserDetails loadUserById(String userId) throws UsernameNotFoundException {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with ID: " + userId));
        return com.letsplay.security.UserDetailsImpl.build(user);
    }

    // Business logic methods moved from UserController
    public User createUser(User user) {
        if (userRepository.existsByUsername(user.getUsername())) {
            throw new IllegalArgumentException("Username is already taken!");
        }
        if (userRepository.existsByEmail(user.getEmail())) {
            throw new IllegalArgumentException("Email is already in use!");
        }
        if (user.getRole() == null || user.getRole().isEmpty()) {
            user.setRole("USER");
        }
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        return userRepository.save(user);
    }

    public User updateCurrentUser(User userUpdate, User currentUser) {
        // Validate username
        if (userUpdate.getUsername() != null && (userUpdate.getUsername().length() < 3 || userUpdate.getUsername().length() > 20)) {
            throw new IllegalArgumentException("Username must be between 3 and 20 characters");
        }
        
        // Validate email
        if (userUpdate.getEmail() != null && (!userUpdate.getEmail().contains("@") || userUpdate.getEmail().length() > 50)) {
            throw new IllegalArgumentException("Email should be valid and cannot exceed 50 characters");
        }
        
        // Validate password
        if (userUpdate.getPassword() != null && !userUpdate.getPassword().isEmpty()) {
            if (userUpdate.getPassword().length() < 6 || userUpdate.getPassword().length() > 40) {
                throw new IllegalArgumentException("Password must be between 6 and 40 characters");
            }
            if (!userUpdate.getPassword().matches("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).*$")) {
                throw new IllegalArgumentException("Password must contain at least one uppercase letter, one lowercase letter, and one number");
            }
        }
        
        // Check for duplicate email
        if (userUpdate.getEmail() != null && !userUpdate.getEmail().equals(currentUser.getEmail())) {
            if (userRepository.existsByEmail(userUpdate.getEmail())) {
                throw new IllegalArgumentException("Email is already in use by another user");
            }
        }

        // Check for duplicate username
        if (userUpdate.getUsername() != null && !userUpdate.getUsername().equals(currentUser.getUsername())) {
            if (userRepository.existsByUsername(userUpdate.getUsername())) {
                throw new IllegalArgumentException("Username is already taken by another user");
            }
        }

        // Update fields
        if (userUpdate.getUsername() != null) {
            currentUser.setUsername(userUpdate.getUsername());
        }
        if (userUpdate.getEmail() != null) {
            currentUser.setEmail(userUpdate.getEmail());
        }
        if (userUpdate.getPassword() != null && !userUpdate.getPassword().isEmpty()) {
            currentUser.setPassword(passwordEncoder.encode(userUpdate.getPassword()));
        }
        
        currentUser.setUpdatedAt(LocalDateTime.now());
        return userRepository.save(currentUser);
    }

    public User updateUserByAdmin(String userId, User userUpdate) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with ID: " + userId));
        
        if (userUpdate.getUsername() != null) {
            user.setUsername(userUpdate.getUsername());
        }
        if (userUpdate.getEmail() != null) {
            user.setEmail(userUpdate.getEmail());
        }
        if (userUpdate.getRole() != null) {
            user.setRole(userUpdate.getRole());
        }
        if (userUpdate.getPassword() != null && !userUpdate.getPassword().isEmpty()) {
            user.setPassword(passwordEncoder.encode(userUpdate.getPassword()));
        }
        
        user.setUpdatedAt(LocalDateTime.now());
        return userRepository.save(user);
    }

    public void deleteCurrentUser(User currentUser) {
        // Delete all user's products first
        List<Product> userProducts = productRepository.findByUserID(currentUser.getId());
        if (!userProducts.isEmpty()) {
            productRepository.deleteAll(userProducts);
        }
        userRepository.delete(currentUser);
    }

    public void deleteUserByAdmin(String userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with ID: " + userId));
        
        // Delete all user's products first
        List<Product> userProducts = productRepository.findByUserID(user.getId());
        if (!userProducts.isEmpty()) {
            productRepository.deleteAll(userProducts);
        }
        userRepository.delete(user);
    }
}
