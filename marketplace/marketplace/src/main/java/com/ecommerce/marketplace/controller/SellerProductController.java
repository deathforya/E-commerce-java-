package com.ecommerce.marketplace.controller;

import com.ecommerce.marketplace.dto.ProductRequest;
import com.ecommerce.marketplace.entity.Product;
import com.ecommerce.marketplace.entity.User;
import com.ecommerce.marketplace.repository.ProductRepository;
import com.ecommerce.marketplace.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.context.SecurityContextHolder;
import java.util.*;

@RestController
@RequestMapping("/api/seller/products")
@CrossOrigin(origins = "*")
public class SellerProductController {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private UserRepository userRepository;

    @GetMapping
    public ResponseEntity<?> getSellerProducts() {
        try {
            String email = SecurityContextHolder.getContext().getAuthentication().getName();
            User user = userRepository.findByEmail(email).orElse(null);
            if (user == null) {
                return ResponseEntity.status(401).body(Map.of("message", "User not found"));
            }
            Long sellerId = user.getId();
            List<Product> products = productRepository.findBySellerId(sellerId);
            return ResponseEntity.ok(products);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", "Error fetching products"));
        }
    }

    @PostMapping
    public ResponseEntity<?> createProduct(@RequestBody ProductRequest request) {
        try {
            String email = SecurityContextHolder.getContext().getAuthentication().getName();
            User seller = userRepository.findByEmail(email).orElse(null);
            if (seller == null) {
                return ResponseEntity.status(401).body(Map.of("message", "User not found"));
            }
            if (seller.getStatus() != User.Status.APPROVED && seller.getStatus() != User.Status.ACTIVE) {
                 // Note: logic in AuthController sets user status to ACTIVE and sellerProfile status to PENDING
                 // In AdminController, it sets both to APPROVED.
                 // So we should check for ACTIVE or APPROVED.
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message", "Seller account not approved"));
            }

            Product product = new Product();
            product.setSeller(seller);
            product.setTitle(request.getTitle());
            product.setDescription(request.getDescription());
            product.setPrice(request.getPrice());
            product.setStockQuantity(request.getStockQuantity());
            product.setCategory(request.getCategory());
            product.setImageUrl(request.getImageUrl());
            product.setStatus(Product.ProductStatus.ACTIVE);

            Product savedProduct = productRepository.save(product);
            return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("message", "Product created", "productId", savedProduct.getId()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", "Error creating product"));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateProduct(@PathVariable Long id, @RequestBody ProductRequest request) {
        try {
            Product product = productRepository.findById(id)
                .orElseThrow(() -> new Exception("Product not found"));

            product.setTitle(request.getTitle());
            product.setDescription(request.getDescription());
            product.setPrice(request.getPrice());
            product.setStockQuantity(request.getStockQuantity());
            product.setCategory(request.getCategory());
            product.setImageUrl(request.getImageUrl());

            productRepository.save(product);
            return ResponseEntity.ok(Map.of("message", "Product updated"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", "Error updating product"));
        }
    }

    @GetMapping("/analytics")
    public ResponseEntity<?> getSellerAnalytics() {
        try {
            String email = SecurityContextHolder.getContext().getAuthentication().getName();
            User user = userRepository.findByEmail(email).orElse(null);
            if (user == null) return ResponseEntity.status(401).body(Map.of("message", "User not found"));
            
            List<Product> products = productRepository.findBySellerId(user.getId());
            int totalViews = products.stream().mapToInt(Product::getViews).sum();
            int totalSales = products.stream().mapToInt(Product::getSalesCount).sum();
            
            return ResponseEntity.ok(Map.of(
                "totalProducts", products.size(),
                "totalViews", totalViews,
                "totalSales", totalSales
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", "Error fetching analytics"));
        }
    }

    @PatchMapping("/{id}/toggle-status")
    public ResponseEntity<?> toggleProductStatus(@PathVariable Long id) {
        try {
            Product product = productRepository.findById(id)
                .orElseThrow(() -> new Exception("Product not found"));
            
            if (product.getStatus() == Product.ProductStatus.ACTIVE) {
                product.setStatus(Product.ProductStatus.INACTIVE);
            } else {
                product.setStatus(Product.ProductStatus.ACTIVE);
            }
            
            productRepository.save(product);
            return ResponseEntity.ok(Map.of("message", "Product status updated", "newStatus", product.getStatus()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", "Error toggling status"));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteProduct(@PathVariable Long id) {
        try {
            Product product = productRepository.findById(id)
                .orElseThrow(() -> new Exception("Product not found"));
            productRepository.delete(product);
            return ResponseEntity.ok(Map.of("message", "Product deleted"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", "Error deleting product"));
        }
    }
}
