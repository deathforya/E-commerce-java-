package com.ecommerce.marketplace.controller;

import com.ecommerce.marketplace.dto.OrderRequest;
import com.ecommerce.marketplace.entity.*;
import com.ecommerce.marketplace.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.context.SecurityContextHolder;
import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.util.*;

@RestController
@RequestMapping("/api/orders")
@CrossOrigin(origins = "*")
public class OrderController {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CartItemRepository cartItemRepository;

    @Autowired
    private UserRepository userRepository;

    @GetMapping
    public ResponseEntity<?> getUserOrders() {
        try {
            String email = SecurityContextHolder.getContext().getAuthentication().getName();
            User user = userRepository.findByEmail(email).orElse(null);
            if (user == null) {
                return ResponseEntity.status(401).body(Map.of("message", "User not found"));
            }
            Long userId = user.getId();
            List<Order> orders = orderRepository.findByUserId(userId);
            return ResponseEntity.ok(orders);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", "Error fetching orders"));
        }
    }

    @GetMapping("/admin")
    public ResponseEntity<?> getAllOrders() {
        try {
            return ResponseEntity.ok(orderRepository.findAll());
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", "Error fetching orders"));
        }
    }

    @GetMapping("/seller")
    public ResponseEntity<?> getSellerOrders() {
        try {
            String email = SecurityContextHolder.getContext().getAuthentication().getName();
            User user = userRepository.findByEmail(email).orElse(null);
            if (user == null) {
                return ResponseEntity.status(401).body(Map.of("message", "User not found"));
            }
            return ResponseEntity.ok(orderRepository.findBySellerId(user.getId()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", "Error fetching seller orders"));
        }
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<?> updateOrderStatus(@PathVariable Long id, @RequestBody Map<String, String> request) {
        try {
            Order order = orderRepository.findById(id)
                .orElseThrow(() -> new Exception("Order not found"));
            String status = request.get("status");
            order.setStatus(Order.OrderStatus.valueOf(status.toUpperCase()));
            orderRepository.save(order);
            return ResponseEntity.ok(Map.of("message", "Order status updated"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", "Error updating order status"));
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getOrderDetail(@PathVariable Long id) {
        try {
            Order order = orderRepository.findById(id)
                .orElseThrow(() -> new Exception("Order not found"));
            return ResponseEntity.ok(order);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", "Order not found"));
        }
    }

    @PostMapping
    @Transactional
    public ResponseEntity<?> placeOrder(@RequestBody OrderRequest request) {
        try {
            String email = SecurityContextHolder.getContext().getAuthentication().getName();
            User user = userRepository.findByEmail(email).orElse(null);
            if (user == null) {
                return ResponseEntity.status(401).body(Map.of("message", "User not found"));
            }
            Long userId = user.getId();
            Cart cart = cartRepository.findByUserId(userId).orElse(null);

            if (cart == null || cart.getItems() == null || cart.getItems().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("message", "Cart is empty"));
            }

            Order order = new Order();
            order.setUser(user);
            order.setOrderNumber("ORD-" + System.currentTimeMillis());
            order.setShippingAddress(request.getShippingAddress());
            order.setPaymentMethod(request.getPaymentMethod());
            order.setStatus(Order.OrderStatus.PENDING);

            BigDecimal totalAmount = BigDecimal.ZERO;
            List<OrderItem> orderItems = new ArrayList<>();

            for (CartItem cartItem : cart.getItems()) {
                OrderItem orderItem = new OrderItem();
                orderItem.setOrder(order);
                orderItem.setProduct(cartItem.getProduct());
                orderItem.setSeller(cartItem.getProduct().getSeller());
                orderItem.setQuantity(cartItem.getQuantity());
                orderItem.setPrice(cartItem.getPrice());
                orderItem.setSubtotal(cartItem.getPrice().multiply(new BigDecimal(cartItem.getQuantity())));
                orderItems.add(orderItem);

                totalAmount = totalAmount.add(orderItem.getSubtotal());

                // Reduce stock
                Product product = cartItem.getProduct();
                product.setStockQuantity(product.getStockQuantity() - cartItem.getQuantity());
                productRepository.save(product);
            }

            order.setTotalAmount(totalAmount);
            order.setItems(orderItems);

            Order savedOrder = orderRepository.save(order);

            // Clear cart
            cart.getItems().clear();
            cartRepository.save(cart);

            return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of(
                    "message", "Order placed successfully",
                    "orderId", savedOrder.getId(),
                    "orderNumber", savedOrder.getOrderNumber()
                ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", "Error placing order: " + e.getMessage()));
        }
    }
}
