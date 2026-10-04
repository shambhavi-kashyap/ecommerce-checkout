package com.example.demo.controller;

import com.example.demo.entity.Cart;
import com.example.demo.entity.CartItem;
import com.example.demo.entity.Product;
import com.example.demo.repository.CartItemRepository;
import com.example.demo.repository.CartRepository;
import com.example.demo.repository.ProductRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/carts")
public class CartController {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;

    public CartController(CartRepository cartRepository, CartItemRepository cartItemRepository, ProductRepository productRepository) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.productRepository = productRepository;
    }

    @PostMapping
    public ResponseEntity<Map<String, String>> createCart() {
        Cart cart = new Cart();
        cartRepository.save(cart);
        return ResponseEntity.ok(Map.of("id", cart.getId(), "status", cart.getStatus()));
    }

    @PostMapping("/{cartId}/items")
    public ResponseEntity<?> addOrUpdateItem(@PathVariable String cartId, @RequestBody ItemRequest request) {
        if (request.quantity() <= 0) {
            return ResponseEntity.badRequest().body(Map.of("error_code", "INVALID_QUANTITY"));
        }

        Optional<Cart> cartOpt = cartRepository.findById(cartId);
        if (cartOpt.isEmpty()) return ResponseEntity.status(404).body(Map.of("error_code", "CART_NOT_FOUND"));
        
        Cart cart = cartOpt.get();
        if (!"ACTIVE".equals(cart.getStatus())) {
            return ResponseEntity.badRequest().body(Map.of("error_code", "CART_NOT_ACTIVE"));
        }

        Optional<Product> productOpt = productRepository.findById(request.productId());
        if (productOpt.isEmpty()) return ResponseEntity.status(404).body(Map.of("error_code", "PRODUCT_NOT_FOUND"));

        CartItem cartItem = cartItemRepository.findByCartIdAndProductId(cartId, request.productId()).orElse(new CartItem(cart, productOpt.get(), 0));
        cartItem.setQuantity(cartItem.getQuantity() + request.quantity());
        
        cartItemRepository.save(cartItem);
        return ResponseEntity.ok(Map.of("message", "Item added successfully"));
    }

    @GetMapping("/{cartId}")
    public ResponseEntity<?> viewCart(@PathVariable String cartId) {
        Optional<Cart> cartOpt = cartRepository.findById(cartId);
        if (cartOpt.isEmpty()) return ResponseEntity.status(404).body(Map.of("error_code", "CART_NOT_FOUND"));

        Cart cart = cartOpt.get();
        int totalCents = 0;
        List<Map<String, Object>> itemsList = new java.util.ArrayList<>();

        for (CartItem item : cart.getItems()) {
            int lineTotal = item.getQuantity() * item.getProduct().getPriceCents();
            totalCents += lineTotal;
            itemsList.add(Map.of(
                "product_id", item.getProduct().getId(),
                "name", item.getProduct().getName(),
                "quantity", item.getQuantity(),
                "unit_price_cents", item.getProduct().getPriceCents(),
                "line_total_cents", lineTotal
            ));
        }

        Map<String, Object> response = new HashMap<>();
        response.put("cart_id", cart.getId());
        response.put("status", cart.getStatus());
        response.put("items", itemsList);
        response.put("total_cents", totalCents);

        return ResponseEntity.ok(response);
    }

    public record ItemRequest(String productId, Integer quantity) {}
}