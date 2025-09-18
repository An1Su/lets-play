package com.letsplay.controller;

import com.letsplay.dto.ApiResponse;
import com.letsplay.dto.ProductCreateRequest;
import com.letsplay.dto.ProductUpdateRequest;
import com.letsplay.model.Product;
import com.letsplay.model.User;
import com.letsplay.repository.ProductRepository;
import com.letsplay.repository.UserRepository;
import com.letsplay.util.InputSanitizer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductController {
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final InputSanitizer inputSanitizer;
    @Autowired
    public ProductController(ProductRepository productRepository, InputSanitizer inputSanitizer, UserRepository userRepository) {
        this.productRepository = productRepository;
        this.inputSanitizer = inputSanitizer;
        this.userRepository = userRepository;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<Product>>> getAllProducts() {
        List<Product> products = productRepository.findAll();
        return ResponseEntity.ok(ApiResponse.success("Products retrieved successfully", products));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getProductById(@PathVariable String id) {
        // Sanitize input to prevent MongoDB injection
        String sanitizedId = inputSanitizer.sanitizeString(id);
        if (!inputSanitizer.isValidInput(id)) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Invalid product ID input"));
        }
        
        return productRepository.findById(sanitizedId)
            .map(product -> ResponseEntity.ok(ApiResponse.success("Product retrieved successfully", product)))
            .orElse(ResponseEntity.notFound().build());
    }


    @GetMapping("/search")
    public ResponseEntity<ApiResponse<List<Product>>> searchProducts(@RequestParam String name) {
        // Sanitize input to prevent MongoDB injection
        String sanitizedName = inputSanitizer.sanitizeString(name);
        if (!inputSanitizer.isValidInput(name)) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Invalid search input"));
        }
        
        List<Product> products = productRepository.findByNameContainingIgnoreCase(sanitizedName);
        return ResponseEntity.ok(ApiResponse.success("Search completed successfully", products));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Product>> createProduct(@AuthenticationPrincipal UserDetails userDetails, @Valid @RequestBody ProductCreateRequest productRequest) {
        try {
            User authenticatedUser = authUser(userDetails);
            
            // Create Product entity from request
            Product product = new Product();
            product.setName(productRequest.getName());
            product.setDescription(productRequest.getDescription());
            product.setPrice(productRequest.getPrice());
            product.setUserID(authenticatedUser.getId());
            
            Product savedProduct = productRepository.save(product);
            return ResponseEntity.ok(ApiResponse.success("Product created successfully", savedProduct));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(ApiResponse.error(ex.getMessage()));
        } catch (Exception ex) {
            return ResponseEntity.internalServerError().body(ApiResponse.error("Failed to create product: " + ex.getMessage()));
        }
    }

    public User authUser(UserDetails userDetails) {
        String username = userDetails.getUsername();
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("Authenticated user not found in database"));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> updateProduct(@PathVariable String id, @Valid @RequestBody ProductUpdateRequest updateRequest) {
        // Sanitize input to prevent MongoDB injection
        String sanitizedId = inputSanitizer.sanitizeString(id);
        if (!inputSanitizer.isValidInput(id)) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Invalid product ID input"));
        }
        
        return productRepository.findById(sanitizedId)
            .map(product -> {
                // Only update fields that are provided
                if (updateRequest.hasName()) {
                    product.setName(updateRequest.getName());
                }
                if (updateRequest.hasDescription()) {
                    product.setDescription(updateRequest.getDescription());
                }
                if (updateRequest.hasPrice()) {
                    product.setPrice(updateRequest.getPrice());
                }
                
                product.setUpdatedAt(LocalDateTime.now());
                Product savedProduct = productRepository.save(product);
                return ResponseEntity.ok(ApiResponse.success("Product updated successfully", savedProduct));
            })
            .orElse(ResponseEntity.notFound().build());
    }

    // ========== USER OWN PRODUCTS MANAGEMENT ==========
    
    @GetMapping("/my-products")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<?> getMyProducts(@AuthenticationPrincipal UserDetails userDetails) {
        try {
            User currentUser = getUserFromUserDetails(userDetails);
            List<Product> myProducts = productRepository.findByUserID(currentUser.getId());
            return ResponseEntity.ok(ApiResponse.success("My products retrieved successfully", myProducts));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(ApiResponse.error(ex.getMessage()));
        }
    }

    @PutMapping("/my-products/{id}")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<?> updateMyProduct(@PathVariable String id, @Valid @RequestBody ProductUpdateRequest updateRequest, @AuthenticationPrincipal UserDetails userDetails) {
        try {
            // Sanitize input to prevent MongoDB injection
            String sanitizedId = inputSanitizer.sanitizeString(id);
            if (!inputSanitizer.isValidInput(id)) {
                return ResponseEntity.badRequest().body(ApiResponse.error("Invalid product ID input"));
            }
            
            User currentUser = getUserFromUserDetails(userDetails);
            
            return productRepository.findById(sanitizedId)
                .map(product -> {
                    // Check if user owns this product
                    if (!product.getUserID().equals(currentUser.getId())) {
                        return ResponseEntity.status(403)
                            .body(ApiResponse.error("You can only update your own products"));
                    }
                    
                    // Only update fields that are provided
                    if (updateRequest.hasName()) {
                        product.setName(updateRequest.getName());
                    }
                    if (updateRequest.hasDescription()) {
                        product.setDescription(updateRequest.getDescription());
                    }
                    if (updateRequest.hasPrice()) {
                        product.setPrice(updateRequest.getPrice());
                    }
                    
                    product.setUpdatedAt(LocalDateTime.now());
                    Product savedProduct = productRepository.save(product);
                    return ResponseEntity.ok(ApiResponse.success("Product updated successfully", savedProduct));
                })
                .orElse(ResponseEntity.notFound().build());
                
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(ApiResponse.error(ex.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<?> deleteProduct(@PathVariable String id, @AuthenticationPrincipal UserDetails userDetails) {
        try {
            // Sanitize input to prevent MongoDB injection
            String sanitizedId = inputSanitizer.sanitizeString(id);
            if (!inputSanitizer.isValidInput(id)) {
                return ResponseEntity.badRequest().body(ApiResponse.error("Invalid product ID input"));
            }
            
            User currentUser = getUserFromUserDetails(userDetails);
            
            return productRepository.findById(sanitizedId)
                .map(product -> {
                    // Check if user owns this product or is admin
                    boolean isOwner = product.getUserID().equals(currentUser.getId());
                    boolean isAdmin = userDetails.getAuthorities().stream()
                        .anyMatch(auth -> auth.getAuthority().equals("ROLE_ADMIN"));
                    
                    if (!isOwner && !isAdmin) {
                        return ResponseEntity.status(403)
                            .body(ApiResponse.error("You can only delete your own products"));
                    }
                    
                    productRepository.delete(product);
                    return ResponseEntity.ok(ApiResponse.success("Product deleted successfully"));
                })
                .orElse(ResponseEntity.notFound().build());
                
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
