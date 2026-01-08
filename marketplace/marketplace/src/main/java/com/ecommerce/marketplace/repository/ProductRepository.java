package com.ecommerce.marketplace.repository;

import com.ecommerce.marketplace.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findBySellerId(Long sellerId);
    Page<Product> findByCategory(String category, Pageable pageable);
    Page<Product> findByTitleContainingOrDescriptionContaining(String title, String description, Pageable pageable);
    Page<Product> findByStatusAndStockQuantityGreaterThan(Product.ProductStatus status, Integer stock, Pageable pageable);
}
