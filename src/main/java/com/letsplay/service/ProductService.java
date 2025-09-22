package com.letsplay.service;

import com.letsplay.dto.ProductCreateRequest;
import com.letsplay.dto.ProductUpdateRequest;
import com.letsplay.model.Product;
import com.letsplay.model.User;
import com.letsplay.repository.ProductRepository;
import com.letsplay.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PostAuthorize;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ProductService {
    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private UserRepository userRepository;

    public List<Product> getProducts() {
        return productRepository.findAll();
    }

    public List<Product> getProducts(String userID) {
        return productRepository.findByUserID(userID);
    }

    public Product registerProduct(Product product, String ownerId) {
        product.setUserID(ownerId);
        return productRepository.save(product);
    }

    public Product getProductById(String productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found with ID: " + productId));
        return product;
    }

    public Product updateProduct(String productID, Product productUpdateDto, User currentUser) {
        Product product = productRepository.findById(productID)
                .orElseThrow(() -> new IllegalArgumentException("product with this ID " + productID + " is not in the database"));
        
        if (!product.getUserID().equals(currentUser.getId())) {
            throw new AccessDeniedException("you can not change this product");
        }

        if (productUpdateDto.getName() != null && !productUpdateDto.getName().isBlank()) {
            product.setName(productUpdateDto.getName());
        }
        if (productUpdateDto.getPrice() != null) {
            product.setPrice(productUpdateDto.getPrice());
        }
        if (productUpdateDto.getDescription() != null && !productUpdateDto.getDescription().isBlank()) {
            product.setDescription(productUpdateDto.getDescription());
        }
   

        return productRepository.save(product);
    }

    public Product updateProductByAdmin(String productID, Product productUpdateDto) {
        Product product = productRepository.findById(productID)
                .orElseThrow(() -> new IllegalArgumentException("No product found with ID: " + productID));

        if (productUpdateDto.getName() != null && !productUpdateDto.getName().isBlank()) {
            product.setName(productUpdateDto.getName());
        }
        if (productUpdateDto.getPrice() != null) {
            product.setPrice(productUpdateDto.getPrice());
        }
        if (productUpdateDto.getDescription() != null && !productUpdateDto.getDescription().isBlank()) {
            product.setDescription(productUpdateDto.getDescription());
        }

    
        if (productUpdateDto.getUserID() != null && !productUpdateDto.getUserID().isBlank()) {
            userRepository.findById(productUpdateDto.getUserID())
                    .orElseThrow(() -> new IllegalArgumentException("No user with the provided ID found: " + productUpdateDto.getUserID()));
            product.setUserID(productUpdateDto.getUserID());
        }

        return productRepository.save(product);
    }

    public void deleteProduct(String productId, User currentUser) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found with ID: " + productId));
        if (!product.getUserID().equals(currentUser.getId())) {
            throw new AccessDeniedException("You do not have permission to delete this product.");
        }
        productRepository.deleteById(productId);
    }

    public void deleteProductByAdmin(String productId) {
        if (!productRepository.existsById(productId)) {
            throw new IllegalArgumentException("Product not found with ID: " + productId);
        }
        productRepository.deleteById(productId);
    }

    // New methods to handle DTOs from ProductController
    public Product createProduct(ProductCreateRequest productRequest, User authenticatedUser) {
        Product product = new Product();
        product.setName(productRequest.getName());
        product.setDescription(productRequest.getDescription());
        product.setPrice(productRequest.getPrice());
        product.setUserID(authenticatedUser.getId());
        return productRepository.save(product);
    }

    public Product updateProductWithDto(String productId, ProductUpdateRequest updateRequest) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found with ID: " + productId));
        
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

    public Product updateMyProductWithDto(String productId, ProductUpdateRequest updateRequest, User currentUser) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found with ID: " + productId));
        
        if (!product.getUserID().equals(currentUser.getId())) {
            throw new AccessDeniedException("You can only update your own products");
        }
        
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

    public void deleteProductWithAuth(String productId, User currentUser, boolean isAdmin) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found with ID: " + productId));
        
        boolean isOwner = product.getUserID().equals(currentUser.getId());
        
        if (!isOwner && !isAdmin) {
            throw new AccessDeniedException("You can only delete your own products");
        }
        
        productRepository.delete(product);
    }
}
