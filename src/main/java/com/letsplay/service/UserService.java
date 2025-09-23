package com.letsplay.service;

import com.letsplay.model.User;
import com.letsplay.model.Product;
import com.letsplay.repository.UserRepository;
import com.letsplay.repository.ProductRepository;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class UserService implements UserDetailsService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ProductRepository productRepository;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder, ProductRepository productRepository) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.productRepository = productRepository;
    }

    // AUTHENTICATION METHODS 
    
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

    // USER CREATION METHODS
    
    public User registerUser(User user) {
        return createUser(user, "USER");
    }

    public User createUser(User user) {
        return createUser(user, "USER");
    }

    public User createUser(User user, String defaultRole) {
        validateUserCreation(user);
        if (user.getRole() == null || user.getRole().isEmpty()) {
            user.setRole(defaultRole);
        }
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());
        return userRepository.save(user);
    }

    // USER UPDATE METHODS
    
    public User updateUser(String userId, User userUpdate, User currentUser) {
        User userToUpdate = getUserForUpdate(userId, currentUser);
        validateUserUpdate(userUpdate, userToUpdate);
        applyUserUpdates(userToUpdate, userUpdate, currentUser);
        userToUpdate.setUpdatedAt(LocalDateTime.now());
        return userRepository.save(userToUpdate);
    }

    // USER DELETE METHODS
    
    public void deleteUser(String userId, User currentUser) {
        User userToDelete = getUserForDeletion(userId, currentUser);
        deleteUserProducts(userToDelete.getId());
        userRepository.delete(userToDelete);
    }

    // VALIDATION METHODS
    
    private void validateUserCreation(User user) {
        // Validate uniqueness (field validation handled by SignupRequest @Valid)
        if (userRepository.existsByUsername(user.getUsername())) {
            throw new IllegalArgumentException("Username is already taken!");
        }
        if (userRepository.existsByEmail(user.getEmail())) {
            throw new IllegalArgumentException("Email is already in use!");
        }
    }

    private void validateUserUpdate(User userUpdate, User existingUser) {
        validateUsername(userUpdate.getUsername());
        validateEmail(userUpdate.getEmail());
        validatePassword(userUpdate.getPassword());
        validateUniqueEmail(userUpdate.getEmail(), existingUser.getEmail());
        validateUniqueUsername(userUpdate.getUsername(), existingUser.getUsername());
    }

    private void validateUsername(String username) {
        if (username != null && (username.length() < 3 || username.length() > 20)) {
            throw new IllegalArgumentException("Username must be between 3 and 20 characters");
        }
    }

    private void validateEmail(String email) {
        if (email != null && (!email.contains("@") || email.length() > 50)) {
            throw new IllegalArgumentException("Email should be valid and cannot exceed 50 characters");
        }
    }

    private void validatePassword(String password) {
        if (password != null && !password.isEmpty()) {
            if (password.length() < 6 || password.length() > 40) {
                throw new IllegalArgumentException("Password must be between 6 and 40 characters");
            }
            if (!password.matches("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).*$")) {
                throw new IllegalArgumentException("Password must contain at least one uppercase letter, one lowercase letter, and one number");
            }
        }
    }

    private void validateUniqueEmail(String newEmail, String currentEmail) {
        if (newEmail != null && !newEmail.equals(currentEmail) && userRepository.existsByEmail(newEmail)) {
            throw new IllegalArgumentException("Email is already in use by another user");
        }
    }

    private void validateUniqueUsername(String newUsername, String currentUsername) {
        if (newUsername != null && !newUsername.equals(currentUsername) && userRepository.existsByUsername(newUsername)) {
            throw new IllegalArgumentException("Username is already taken by another user");
        }
    }

    // HELPER METHODS
    
    private User getUserForUpdate(String userId, User currentUser) {
        if ("ADMIN".equals(currentUser.getRole())) {
            return userRepository.findById(userId)
                    .orElseThrow(() -> new IllegalArgumentException("User not found with ID: " + userId));
        } else {
            if (!currentUser.getId().equals(userId)) {
                throw new IllegalArgumentException("You can only update your own account");
            }
            return currentUser;
        }
    }

    private User getUserForDeletion(String userId, User currentUser) {
        if ("ADMIN".equals(currentUser.getRole())) {
            return userRepository.findById(userId)
                    .orElseThrow(() -> new IllegalArgumentException("User not found with ID: " + userId));
        } else {
            if (!currentUser.getId().equals(userId)) {
                throw new IllegalArgumentException("You can only delete your own account");
            }
            return currentUser;
        }
    }

    private void applyUserUpdates(User userToUpdate, User userUpdate, User currentUser) {
        if (userUpdate.getUsername() != null) {
            userToUpdate.setUsername(userUpdate.getUsername());
        }
        if (userUpdate.getEmail() != null) {
            userToUpdate.setEmail(userUpdate.getEmail());
        }
        if (userUpdate.getPassword() != null && !userUpdate.getPassword().isEmpty()) {
            userToUpdate.setPassword(passwordEncoder.encode(userUpdate.getPassword()));
        }
        if ("ADMIN".equals(currentUser.getRole()) && userUpdate.getRole() != null) {
            userToUpdate.setRole(userUpdate.getRole());
        }
    }

    private void deleteUserProducts(String userId) {
        List<Product> userProducts = productRepository.findByUserID(userId);
        if (!userProducts.isEmpty()) {
            productRepository.deleteAll(userProducts);
        }
    }
}
