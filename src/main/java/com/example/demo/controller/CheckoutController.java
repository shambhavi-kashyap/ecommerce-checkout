package com.example.demo.controller;

import com.example.demo.entity.*;
import com.example.demo.repository.*;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@RestController
@RequestMapping("/checkout")
public class CheckoutController {

    private final CartRepository cartRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final OrderLineRepository orderLineRepository;
    private final CouponRepository couponRepository;
    private final IdempotencyKeyRepository idempotencyKeyRepository;

    public CheckoutController(CartRepository cartRepository, ProductRepository productRepository, 
                              OrderRepository orderRepository, OrderLineRepository orderLineRepository, 
                              CouponRepository couponRepository, IdempotencyKeyRepository idempotencyKeyRepository) {
        this.cartRepository = cartRepository;
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.orderLineRepository = orderLineRepository;
        this.couponRepository = couponRepository;
        this.idempotencyKeyRepository = idempotencyKeyRepository;
    }

    @PostMapping
    @Transactional
    public ResponseEntity<?> checkout(@RequestHeader("Idempotency-Key") String idempotencyKey, 
                                      @RequestBody CheckoutRequest request) {
        
        Optional<IdempotencyKey> existingKey = idempotencyKeyRepository.findById(idempotencyKey);
        if (existingKey.isPresent()) {
            IdempotencyKey key = existingKey.get();
            return ResponseEntity.status(key.getStatusCode())
                    .header("Content-Type", "application/json")
                    .body(key.getResponseBody());
        }

        Optional<Cart> cartOpt = cartRepository.findById(request.cartId());
        if (cartOpt.isEmpty()) return saveAndReturnError(idempotencyKey, 404, "CART_NOT_FOUND");
        
        Cart cart = cartOpt.get();
        if ("CHECKED_OUT".equals(cart.getStatus())) {
            return saveAndReturnError(idempotencyKey, 400, "CART_ALREADY_CHECKED_OUT");
        }
        if (cart.getItems().isEmpty()) {
            return saveAndReturnError(idempotencyKey, 400, "CART_EMPTY");
        }

        int grossCents = 0;
        for (CartItem item : cart.getItems()) {
            Product lockedProduct = productRepository.findByIdWithLock(item.getProduct().getId()).get();
            
            if (lockedProduct.getInventory() < item.getQuantity()) {
                return saveAndReturnError(idempotencyKey, 409, "INSUFFICIENT_INVENTORY_" + lockedProduct.getId());
            }
            grossCents += item.getQuantity() * lockedProduct.getPriceCents();
        }

        int discountCents = 0;
        Coupon coupon = null;
        if (request.couponCode() != null) {
            Optional<Coupon> couponOpt = couponRepository.findById(request.couponCode());
            if (couponOpt.isEmpty() || "REDEEMED".equals(couponOpt.get().getStatus())) {
                return saveAndReturnError(idempotencyKey, 400, "INVALID_OR_USED_COUPON");
            }
            coupon = couponOpt.get();
            discountCents = (int) Math.floor(grossCents * (coupon.getDiscountPct() / 100.0));
        }

        int netCents = Math.max(0, grossCents - discountCents);

        cart.setStatus("CHECKED_OUT");
        cartRepository.save(cart);

        Order order = new Order(cart.getId(), grossCents, discountCents, netCents);
        orderRepository.save(order);

        for (CartItem item : cart.getItems()) {
            Product lockedProduct = productRepository.findByIdWithLock(item.getProduct().getId()).get();
            lockedProduct.setInventory(lockedProduct.getInventory() - item.getQuantity());
            productRepository.save(lockedProduct);

            int lineTotal = item.getQuantity() * lockedProduct.getPriceCents();
            orderLineRepository.save(new OrderLine(order.getId(), lockedProduct.getId(), 
                    lockedProduct.getName(), item.getQuantity(), lockedProduct.getPriceCents(), lineTotal));
        }

        if (coupon != null) {
            coupon.setStatus("REDEEMED");
            coupon.setRedeemedOrderId(order.getId());
            couponRepository.save(coupon);
        }

        String successPayload = String.format("{\"status\":\"SUCCESS\",\"order_id\":\"%s\",\"gross_cents\":%d,\"discount_cents\":%d,\"net_cents\":%d}", 
                order.getId(), grossCents, discountCents, netCents);
                
        idempotencyKeyRepository.save(new IdempotencyKey(idempotencyKey, successPayload, 200));
        
        return ResponseEntity.ok()
                .header("Content-Type", "application/json")
                .body(successPayload);
    }

    private ResponseEntity<?> saveAndReturnError(String key, int status, String errorCode) {
        String errorBody = String.format("{\"error_code\":\"%s\"}", errorCode);
        idempotencyKeyRepository.save(new IdempotencyKey(key, errorBody, status));
        
        return ResponseEntity.status(status)
                .header("Content-Type", "application/json")
                .body(errorBody);
    }

    public record CheckoutRequest(String cartId, String couponCode) {}
}