package com.ecommerce.marketplace.controller;

import com.ecommerce.marketplace.dto.*;
import com.ecommerce.marketplace.entity.*;
import com.ecommerce.marketplace.repository.*;
import com.ecommerce.marketplace.security.JwtUtil;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*")
public class AuthController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private SellerProfileRepository sellerProfileRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private com.ecommerce.marketplace.service.EmailService emailService;

    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            return ResponseEntity.badRequest()
                .body(Map.of("message", "Email already registered"));
        }

        User user = new User();
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setName(request.getName());
        user.setRole(User.Role.valueOf(request.getRole().toUpperCase()));
        
        // Simple verification flow for PRD compliance
        String token = UUID.randomUUID().toString();
        user.setVerificationToken(token);
        user.setVerified(false);
        user.setStatus(request.getRole().equalsIgnoreCase("seller") ? User.Status.PENDING : User.Status.ACTIVE);

        User savedUser = userRepository.save(user);

        if (request.getRole().equalsIgnoreCase("seller")) {
            SellerProfile profile = new SellerProfile();
            profile.setUser(savedUser);
            profile.setBusinessName(request.getBusinessName());
            profile.setBusinessAddress(request.getBusinessAddress());
            profile.setPhone(request.getPhone());
            profile.setApprovalStatus(SellerProfile.ApprovalStatus.PENDING);
            sellerProfileRepository.save(profile);
        }

        emailService.sendVerificationEmail(user.getEmail(), token);

        return ResponseEntity.status(HttpStatus.CREATED)
            .body(Map.of(
                "message", "Registration successful. Please verify your email.",
                "userId", savedUser.getId()
            ));
    }

    @GetMapping("/verify")
    public ResponseEntity<?> verifyEmail(@RequestParam String token) {
        User user = userRepository.findByVerificationToken(token);
        if (user == null) {
            return ResponseEntity.badRequest().body(Map.of("message", "Invalid verification token"));
        }
        user.setVerified(true);
        user.setVerificationToken(null);
        userRepository.save(user);
        return ResponseEntity.ok(Map.of("message", "Email verified successfully"));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request) {
        Optional<User> userOpt = userRepository.findByEmail(request.getEmail());

        if (userOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("message", "Invalid credentials"));
        }

        User user = userOpt.get();
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("message", "Invalid credentials"));
        }

        String token = jwtUtil.generateToken(user.getEmail(), user.getRole().toString());

        AuthResponse response = new AuthResponse();
        response.setToken(token);
        response.setUserId(user.getId());
        response.setEmail(user.getEmail());
        response.setName(user.getName());
        response.setRole(user.getRole().toString());
        response.setStatus(user.getStatus().toString());

        if (user.getRole() == User.Role.SELLER) {
            SellerProfile profile = sellerProfileRepository.findByUserId(user.getId());
            if (profile != null) {
                response.setStatus(profile.getApprovalStatus().toString());
            }
        }

        return ResponseEntity.ok(response);
    }
}
