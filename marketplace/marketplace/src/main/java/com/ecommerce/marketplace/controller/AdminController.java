package com.ecommerce.marketplace.controller;

import com.ecommerce.marketplace.entity.*;
import com.ecommerce.marketplace.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/admin")
@CrossOrigin(origins = "*")
public class AdminController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private SellerProfileRepository sellerProfileRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private com.ecommerce.marketplace.service.EmailService emailService;

    @GetMapping("/users")
    public ResponseEntity<?> getAllUsers() {
        return ResponseEntity.ok(userRepository.findAll());
    }

    @GetMapping("/products")
    public ResponseEntity<?> getAllProducts() {
        return ResponseEntity.ok(productRepository.findAll());
    }

    @GetMapping("/sellers")
    public ResponseEntity<?> getAllSellers(@RequestParam(required = false) String status) {
        List<User> sellers = userRepository.findByRole(User.Role.SELLER);
        
        List<Map<String, Object>> response = new ArrayList<>();
        
        for (User seller : sellers) {
            SellerProfile profile = sellerProfileRepository.findByUserId(seller.getId());
            
            if (status != null && profile != null) {
                if (!profile.getApprovalStatus().toString().equals(status)) {
                    continue;
                }
            }
            
            Map<String, Object> sellerData = new HashMap<>();
            sellerData.put("id", seller.getId());
            sellerData.put("email", seller.getEmail());
            sellerData.put("name", seller.getName());
            sellerData.put("createdAt", seller.getCreatedAt());
            
            if (profile != null) {
                sellerData.put("businessName", profile.getBusinessName());
                sellerData.put("businessAddress", profile.getBusinessAddress());
                sellerData.put("phone", profile.getPhone());
                sellerData.put("approvalStatus", profile.getApprovalStatus());
            }
            
            response.add(sellerData);
        }
        
        return ResponseEntity.ok(response);
    }

    @PutMapping("/sellers/{id}/approve")
    public ResponseEntity<?> approveSeller(@PathVariable Long id) {
        User seller = userRepository.findById(id).orElse(null);
        if (seller == null) {
            return ResponseEntity.badRequest().body(Map.of("message", "Seller not found"));
        }

        SellerProfile profile = sellerProfileRepository.findByUserId(id);
        if (profile != null) {
            profile.setApprovalStatus(SellerProfile.ApprovalStatus.APPROVED);
            profile.setApprovedAt(LocalDateTime.now());
            sellerProfileRepository.save(profile);
            
            seller.setStatus(User.Status.APPROVED);
            userRepository.save(seller);
            
            emailService.sendApprovalEmail(seller.getEmail());
        }

        return ResponseEntity.ok(Map.of("message", "Seller approved successfully"));
    }

    @PutMapping("/sellers/{id}/reject")
    public ResponseEntity<?> rejectSeller(@PathVariable Long id, @RequestBody Map<String, String> request) {
        User seller = userRepository.findById(id).orElse(null);
        if (seller == null) {
            return ResponseEntity.badRequest().body(Map.of("message", "Seller not found"));
        }

        SellerProfile profile = sellerProfileRepository.findByUserId(id);
        if (profile != null) {
            String reason = request.get("reason");
            profile.setApprovalStatus(SellerProfile.ApprovalStatus.REJECTED);
            profile.setRejectionReason(reason);
            sellerProfileRepository.save(profile);
            
            seller.setStatus(User.Status.REJECTED);
            userRepository.save(seller);
            
            emailService.sendRejectionEmail(seller.getEmail(), reason);
        }

        return ResponseEntity.ok(Map.of("message", "Seller rejected successfully"));
    }
}
