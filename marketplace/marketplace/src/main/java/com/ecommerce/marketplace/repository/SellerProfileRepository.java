package com.ecommerce.marketplace.repository;

import com.ecommerce.marketplace.entity.SellerProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface SellerProfileRepository extends JpaRepository<SellerProfile, Long> {
    List<SellerProfile> findByApprovalStatus(SellerProfile.ApprovalStatus status);
    SellerProfile findByUserId(Long userId);
}
