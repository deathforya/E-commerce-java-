package com.ecommerce.marketplace.controller;

import com.ecommerce.marketplace.entity.CustomerAddress;
import com.ecommerce.marketplace.entity.User;
import com.ecommerce.marketplace.repository.CustomerAddressRepository;
import com.ecommerce.marketplace.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/addresses")
@CrossOrigin(origins = "*")
public class AddressController {

    @Autowired
    private CustomerAddressRepository addressRepository;

    @Autowired
    private UserRepository userRepository;

    @GetMapping
    public ResponseEntity<?> getMyAddresses() {
        try {
            String email = SecurityContextHolder.getContext().getAuthentication().getName();
            User user = userRepository.findByEmail(email).orElse(null);
            if (user == null) return ResponseEntity.status(401).body(Map.of("message", "User not found"));
            
            return ResponseEntity.ok(addressRepository.findByUserId(user.getId()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", "Error fetching addresses"));
        }
    }

    @PostMapping
    public ResponseEntity<?> addAddress(@RequestBody CustomerAddress address) {
        try {
            String email = SecurityContextHolder.getContext().getAuthentication().getName();
            User user = userRepository.findByEmail(email).orElse(null);
            if (user == null) return ResponseEntity.status(401).body(Map.of("message", "User not found"));
            
            address.setUser(user);
            if (address.getIsDefault()) {
                List<CustomerAddress> others = addressRepository.findByUserId(user.getId());
                others.forEach(o -> {
                    o.setIsDefault(false);
                    addressRepository.save(o);
                });
            }
            return ResponseEntity.ok(addressRepository.save(address));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", "Error adding address"));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteAddress(@PathVariable Long id) {
        try {
            addressRepository.deleteById(id);
            return ResponseEntity.ok(Map.of("message", "Address deleted"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", "Error deleting address"));
        }
    }
}
