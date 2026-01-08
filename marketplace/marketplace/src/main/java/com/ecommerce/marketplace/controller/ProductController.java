package com.ecommerce.marketplace.controller;

import com.ecommerce.marketplace.entity.Product;
import com.ecommerce.marketplace.repository.ProductRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/products")
@CrossOrigin(origins = "*")
public class ProductController {

    @Autowired
    private ProductRepository productRepository;

    @GetMapping
    public ResponseEntity<?> getAllProducts(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int limit) {

        Pageable pageable = PageRequest.of(page, limit, Sort.by("createdAt").descending());
        Page<Product> products;

        try {
            if (search != null && !search.isEmpty()) {
                products = productRepository.findByTitleContainingOrDescriptionContaining(
                    search, search, pageable);
            } else if (category != null && !category.isEmpty()) {
                products = productRepository.findByCategory(category, pageable);
            } else {
                products = productRepository.findByStatusAndStockQuantityGreaterThan(
                    Product.ProductStatus.ACTIVE, 0, pageable);
            }

            Map<String, Object> response = new HashMap<>();
            response.put("products", products.getContent());
            response.put("pagination", Map.of(
                "page", page,
                "limit", limit,
                "total", products.getTotalElements(),
                "pages", products.getTotalPages()
            ));
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", "Error fetching products"));
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getProductById(@PathVariable Long id) {
        try {
            Product product = productRepository.findById(id)
                .orElseThrow(() -> new Exception("Product not found"));
            return ResponseEntity.ok(product);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", "Product not found"));
        }
    }
}
