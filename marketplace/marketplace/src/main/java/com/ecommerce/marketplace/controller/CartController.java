package com.ecommerce.marketplace.controller;

import com.ecommerce.marketplace.dto.CartItemRequest;
import com.ecommerce.marketplace.entity.*;
import com.ecommerce.marketplace.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.context.SecurityContextHolder;
import java.math.BigDecimal;
import java.util.*;

@RestController
@RequestMapping("/api/cart")
@CrossOrigin(origins = "*")
public class CartController {

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private CartItemRepository cartItemRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private UserRepository userRepository;

    @GetMapping
    public ResponseEntity<?> getCart() {
        try {
            String email = SecurityContextHolder.getContext().getAuthentication().getName();
            User user = userRepository.findByEmail(email).orElse(null);
            if (user == null) {
                return ResponseEntity.status(401).body(Map.of("message", "User not found"));
            }
            Long userId = user.getId();

            Cart cart = cartRepository.findByUserId(userId)
                .orElseGet(() -> {
                    Cart newCart = new Cart();
                    newCart.setUser(user);
                    return cartRepository.save(newCart);
                });

            List<Map<String, Object>> items = new ArrayList<>();
            BigDecimal total = BigDecimal.ZERO;

            if (cart.getItems() != null) {
                for (CartItem item : cart.getItems()) {
                    Map<String, Object> itemMap = new HashMap<>();
                    itemMap.put("id", item.getId());
                    itemMap.put("productId", item.getProduct().getId());
                    itemMap.put("title", item.getProduct().getTitle());
                    itemMap.put("price", item.getPrice());
                    itemMap.put("quantity", item.getQuantity());
                    itemMap.put("subtotal", item.getPrice().multiply(new BigDecimal(item.getQuantity())));
                    items.add(itemMap);
                    total = total.add(item.getPrice().multiply(new BigDecimal(item.getQuantity())));
                }
            }

            Map<String, Object> response = new HashMap<>();
            response.put("items", items);
            response.put("total", total);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", "Error fetching cart"));
        }
    }

    @PostMapping("/add")
    public ResponseEntity<?> addToCart(@RequestBody CartItemRequest request) {
        try {
            String email = SecurityContextHolder.getContext().getAuthentication().getName();
            User user = userRepository.findByEmail(email).orElse(null);
            if (user == null) {
                return ResponseEntity.status(401).body(Map.of("message", "User not found"));
            }
            Long userId = user.getId();

            Product product = productRepository.findById(request.getProductId()).orElse(null);
            if (product == null) {
                return ResponseEntity.badRequest().body(Map.of("message", "Product not found"));
            }

            Cart cart = cartRepository.findByUserId(userId)
                .orElseGet(() -> {
                    Cart newCart = new Cart();
                    newCart.setUser(user);
                    return cartRepository.save(newCart);
                });

            Optional<CartItem> existingItem = cartItemRepository.findByCartIdAndProductId(cart.getId(), request.getProductId());
            if (existingItem.isPresent()) {
                CartItem item = existingItem.get();
                item.setQuantity(item.getQuantity() + request.getQuantity());
                cartItemRepository.save(item);
            } else {
                CartItem newItem = new CartItem();
                newItem.setCart(cart);
                newItem.setProduct(product);
                newItem.setQuantity(request.getQuantity());
                newItem.setPrice(product.getPrice());
                cartItemRepository.save(newItem);
            }

            return ResponseEntity.ok(Map.of("message", "Item added to cart"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", "Error adding to cart"));
        }
    }

    @DeleteMapping("/{itemId}")
    public ResponseEntity<?> removeFromCart(@PathVariable Long itemId) {
        try {
            cartItemRepository.deleteById(itemId);
            return ResponseEntity.ok(Map.of("message", "Item removed from cart"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", "Error removing item"));
        }
    }

    @PutMapping("/{itemId}")
    public ResponseEntity<?> updateCartItem(@PathVariable Long itemId, @RequestBody CartItemRequest request) {
        try {
            CartItem item = cartItemRepository.findById(itemId).orElse(null);
            if (item == null) {
                return ResponseEntity.badRequest().body(Map.of("message", "Item not found"));
            }
            item.setQuantity(request.getQuantity());
            cartItemRepository.save(item);
            return ResponseEntity.ok(Map.of("message", "Cart item updated"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", "Error updating item"));
        }
    }
}
