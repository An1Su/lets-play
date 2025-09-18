package com.letsplay.service;

import com.letsplay.model.Product;
import com.letsplay.model.User;
import com.letsplay.repository.ProductRepository;
import com.letsplay.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class UserService implements UserDetailsService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ProductRepository productRepository;
    private final PasswordEncoder encoder;

    @Autowired
    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder, ProductRepository productRepository, PasswordEncoder encoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.productRepository = productRepository;
        this.encoder = encoder;
    }

    public User registerUser(User user) {
        if (userRepository.existsByUsername(user.getUsername())) {
            throw new IllegalArgumentException("Username is already taken!");
        }

        if (userRepository.existsByEmail(user.getEmail())) {
            throw new IllegalArgumentException("Email is already in use!");
        }

        // Create new user account - role is ALWAYS set to USER
        user.setPassword(encoder.encode(user.getPassword()));
        user.setRole("USER");
        return userRepository.save(user);
    }

    public User registerUserByAdmin(User user) {
        userRepository.findByEmail(user.getEmail()).ifPresent(existingUser -> {
            throw new IllegalStateException("Email already in use: " + user.getEmail());
        });

        String hashedPassword = passwordEncoder.encode(user.getPassword());
        user.setPassword(hashedPassword);
        return userRepository.save(user);
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with email: " + email));
        return com.letsplay.security.UserDetailsImpl.build(user);
    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    public User getUserById(String id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("User not found with id: " + id));
    }

    public User getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found with email: " + email));
    }

    public User authUser(UserDetails userDetails) {
        String userEmail = userDetails.getUsername();
        return userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new IllegalArgumentException("Authenticated user not found in database"));
    }

    public boolean isEmailAvailable(String newEmail, String currentUserId) {
        Optional<User> userWithNewEmail = userRepository.findByEmail(newEmail);

        if (userWithNewEmail.isEmpty()) {
            return true;
        }

        return userWithNewEmail.get().getId().equals(currentUserId);
    }

    public User updateUserByAdmin(String ID, User userDetails) {
        User userToUpdate = userRepository.findById(ID)
                .orElseThrow(() -> new IllegalArgumentException("No user found with ID: " + ID));

        if (userDetails.getUsername() != null && !userDetails.getUsername().isBlank()) {
            userToUpdate.setUsername(userDetails.getUsername());
        }
        if (userDetails.getEmail() != null && !userDetails.getEmail().isBlank()) {
            userToUpdate.setEmail(userDetails.getEmail());
        }
        if (userDetails.getRole() != null) {
            userToUpdate.setRole(userDetails.getRole());
        }

        return userRepository.save(userToUpdate);
    }

    /**
     * Deletes the currently authenticated user and all of their products.
     */
    public void deleteCurrentUser(User currentUser) {
        // delete all products associated with this user
        List<Product> productsToDelete = productRepository.findByUserID(currentUser.getId());
        if (!productsToDelete.isEmpty()) {
            productRepository.deleteAll(productsToDelete);
        }

        userRepository.deleteById(currentUser.getId());
    }

    /**
     * Deletes a user by their ID, intended for admin use.
     * Also deletes all products owned by that user.
     */
    @PreAuthorize("hasAuthority('ADMIN')")
    public void deleteUserByAdmin(String userIdToDelete) {
        // Verify user exists before proceeding
        if (!userRepository.existsById(userIdToDelete)) {
            throw new IllegalArgumentException("User not found with ID: " + userIdToDelete);
        }

        // Delete associated products
        List<Product> productsToDelete = productRepository.findByUserID(userIdToDelete);
        if (!productsToDelete.isEmpty()) {
            productRepository.deleteAll(productsToDelete);
        }

        userRepository.deleteById(userIdToDelete);
    }

    public record UserUpdateResult(User updatedUser, boolean tokenInvalidated) {}

    public UserUpdateResult updateUser(User userUpdateDto, User currentUser) {
        boolean tokenInvalidated = false;

        if (userUpdateDto.getUsername() != null && !userUpdateDto.getUsername().isBlank()) {
            currentUser.setUsername(userUpdateDto.getUsername());
        }

        if (userUpdateDto.getPassword() != null && !userUpdateDto.getPassword().isBlank()) {
            String hashedPassword = passwordEncoder.encode(userUpdateDto.getPassword());
            currentUser.setPassword(hashedPassword);
            tokenInvalidated = true; // Password change invalidates old token
        }

        if (userUpdateDto.getEmail() != null && !userUpdateDto.getEmail().isBlank() && !userUpdateDto.getEmail().equals(currentUser.getEmail())) {
            // Check if the new email is already taken by ANOTHER user.
            Optional<User> userWithNewEmail = userRepository.findByEmail(userUpdateDto.getEmail());
            if (userWithNewEmail.isPresent()) {
                throw new IllegalArgumentException("The email '" + userUpdateDto.getEmail() + "' is already taken.");
            }
            currentUser.setEmail(userUpdateDto.getEmail());
            tokenInvalidated = true; // Email change invalidates old token
        }

        User savedUser = userRepository.save(currentUser);
        return new UserUpdateResult(savedUser, tokenInvalidated);
    }
}
