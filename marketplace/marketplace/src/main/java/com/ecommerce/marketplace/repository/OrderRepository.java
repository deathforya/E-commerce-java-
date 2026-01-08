package com.ecommerce.marketplace.repository;

import com.ecommerce.marketplace.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
    List<Order> findByUserId(Long userId);
    
    @org.springframework.data.jpa.repository.Query("SELECT DISTINCT o FROM Order o JOIN o.items i WHERE i.seller.id = :sellerId")
    List<Order> findBySellerId(@org.springframework.data.repository.query.Param("sellerId") Long sellerId);
}
