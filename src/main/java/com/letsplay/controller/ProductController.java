package com.letsplay.controller;

import com.letsplay.dto.ApiResponse;
import com.letsplay.dto.ProductCreateRequest;
import com.letsplay.dto.ProductUpdateRequest;
import com.letsplay.model.Product;
import com.letsplay.model.User;
import com.letsplay.repository.UserRepository;
import com.letsplay.service.ProductService;
import com.letsplay.util.InputSanitizer;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductController {
    private final UserRepository userRepository;
    private final ProductService productService;
    private final InputSanitizer inputSanitizer;

    public ProductController(UserRepository userRepository, ProductService productService, InputSanitizer inputSanitizer) {
        this.userRepository = userRepository;
        this.productService = productService;
        this.inputSanitizer = inputSanitizer;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<Product>>> getAllProducts() {
        List<Product> products = productService.getProducts();
        return ResponseEntity.ok(ApiResponse.success("Products retrieved successfully", products));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getProductById(@PathVariable String id) {
        // Sanitize input to prevent MongoDB injection
        String sanitizedId = inputSanitizer.sanitizeString(id);
        if (!inputSanitizer.isValidInput(id)) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Invalid product ID input"));
        }
        
        try {
            Product product = productService.getProductById(sanitizedId);
            return ResponseEntity.ok(ApiResponse.success("Product retrieved successfully", product));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.notFound().build();
        }
    }


    /*@GetMapping("/search")
    public ResponseEntity<ApiResponse<List<Product>>> searchProducts(@RequestParam String name) {
        // Sanitize input to prevent MongoDB injection
        String sanitizedName = inputSanitizer.sanitizeString(name);
        if (!inputSanitizer.isValidInput(name)) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Invalid search input"));
        }

        List<Product> products = productRepository.findByNameContainingIgnoreCase(sanitizedName);
        return ResponseEntity.ok(ApiResponse.success("Search completed successfully", products));
    }*/

    @PostMapping
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Product>> createProduct(@AuthenticationPrincipal UserDetails userDetails, @Valid @RequestBody ProductCreateRequest productRequest) {
        try {
            User authenticatedUser = getUserFromUserDetails(userDetails);
            Product savedProduct = productService.createProduct(productRequest, authenticatedUser);
            return ResponseEntity.ok(ApiResponse.success("Product created successfully", savedProduct));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(ApiResponse.error(ex.getMessage()));
        } catch (Exception ex) {
            return ResponseEntity.internalServerError().body(ApiResponse.error("Failed to create product: " + ex.getMessage()));
        }
    }


    // ========== USER OWN PRODUCTS MANAGEMENT ==========
    
    @GetMapping("/my-products")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<?> getMyProducts(@AuthenticationPrincipal UserDetails userDetails) {
        try {
            User currentUser = getUserFromUserDetails(userDetails);
            List<Product> myProducts = productService.getProducts(currentUser.getId());
            return ResponseEntity.ok(ApiResponse.success("My products retrieved successfully", myProducts));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(ApiResponse.error(ex.getMessage()));
        }
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<?> updateProduct(@PathVariable String id, @Valid @RequestBody ProductUpdateRequest updateRequest, @AuthenticationPrincipal UserDetails userDetails) {
        try {
            // Sanitize input to prevent MongoDB injection
            String sanitizedId = inputSanitizer.sanitizeString(id);
            if (!inputSanitizer.isValidInput(id)) {
                return ResponseEntity.badRequest().body(ApiResponse.error("Invalid product ID input"));
            }
            
            User currentUser = getUserFromUserDetails(userDetails);
            boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(auth -> auth.getAuthority().equals("ROLE_ADMIN"));
            
            Product updatedProduct;
            if (isAdmin) {
                // Admin can update any product
                Product productUpdate = new Product();
                if (updateRequest.hasName()) productUpdate.setName(updateRequest.getName());
                if (updateRequest.hasDescription()) productUpdate.setDescription(updateRequest.getDescription());
                if (updateRequest.hasPrice()) productUpdate.setPrice(updateRequest.getPrice());
                updatedProduct = productService.updateProductByAdmin(sanitizedId, productUpdate);
            } else {
                // User can only update their own products
                updatedProduct = productService.updateMyProductWithDto(sanitizedId, updateRequest, currentUser);
            }
            return ResponseEntity.ok(ApiResponse.success("Product updated successfully", updatedProduct));
                
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.notFound().build();
        } catch (org.springframework.security.access.AccessDeniedException ex) {
            return ResponseEntity.status(403).body(ApiResponse.error(ex.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<?> deleteProduct(@PathVariable String id, @AuthenticationPrincipal UserDetails userDetails) {
        try {
            // Sanitize input to prevent MongoDB injection
            String sanitizedId = inputSanitizer.sanitizeString(id);
            if (!inputSanitizer.isValidInput(id)) {
                return ResponseEntity.badRequest().body(ApiResponse.error("Invalid product ID input"));
            }
            
            User currentUser = getUserFromUserDetails(userDetails);
            boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(auth -> auth.getAuthority().equals("ROLE_ADMIN"));
            
            productService.deleteProductWithAuth(sanitizedId, currentUser, isAdmin);
            return ResponseEntity.ok(ApiResponse.success("Product deleted successfully"));
                
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.notFound().build();
        } catch (org.springframework.security.access.AccessDeniedException ex) {
            return ResponseEntity.status(403).body(ApiResponse.error(ex.getMessage()));
        }
    }

    private User getUserFromUserDetails(UserDetails userDetails) {
        String username = userDetails.getUsername();
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("Authenticated user not found in database"));
    }
}
