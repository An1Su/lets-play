package com.letsplay.service;

import com.letsplay.dto.ProductRequest;
import com.letsplay.model.Product;
import com.letsplay.model.User;
import com.letsplay.repository.ProductRepository;
import com.letsplay.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ProductService {
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    public ProductService(ProductRepository productRepository, UserRepository userRepository) {
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    // GET METHODS
    
    public List<Product> getAllProducts() {
        return productRepository.findAll();
    }

    public List<Product> getProductsByUser(String userId) {
        return productRepository.findByUserID(userId);
    }

    public Product getProductById(String productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found with ID: " + productId));
    }

    // CREATE METHODS
    
    public Product createProduct(ProductRequest productRequest, User authenticatedUser) {
        // Validate required fields for creation
        if (productRequest.getName() == null || productRequest.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("Product name is required");
        }
        if (productRequest.getPrice() == null) {
            throw new IllegalArgumentException("Product price is required");
        }
        
        Product product = new Product();
        product.setName(productRequest.getName());
        product.setDescription(productRequest.getDescription());
        product.setPrice(productRequest.getPrice());
        product.setUserID(authenticatedUser.getId());
        product.setCreatedAt(LocalDateTime.now());
        product.setUpdatedAt(LocalDateTime.now());
        return productRepository.save(product);
    }

    // UPDATE METHODS
    
    public Product updateProduct(String productId, ProductRequest updateRequest, User currentUser, boolean isAdmin) {
        Product product = getProductById(productId);
        
        // Check permissions
        if (!isAdmin && !product.getUserID().equals(currentUser.getId())) {
            throw new AccessDeniedException("You can only update your own products");
        }
        
        // Update fields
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
        return productRepository.save(product);
    }

    //DELETE METHODS
    
    public void deleteProduct(String productId, User currentUser, boolean isAdmin) {
        Product product = getProductById(productId);
        
        // Check permissions
        if (!isAdmin && !product.getUserID().equals(currentUser.getId())) {
            throw new AccessDeniedException("You can only delete your own products");
        }
        
        productRepository.delete(product);
    }

    //ADMIN METHODS
    
    public Product updateProductByAdmin(String productId, ProductRequest updateRequest) {
        Product product = getProductById(productId);
        
        // Update fields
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
        return productRepository.save(product);
    }

    public void deleteProductByAdmin(String productId) {
        Product product = getProductById(productId);
        productRepository.delete(product);
    }
}
