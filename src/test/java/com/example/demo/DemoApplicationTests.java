package com.example.demo;

import com.example.demo.controller.CartController;
import com.example.demo.controller.CheckoutController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.ResponseEntity;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class DemoApplicationTests {

    @Autowired
    private CartController cartController;

    @Autowired
    private CheckoutController checkoutController;

    @Test
    void testIdempotencyPreventsDuplicateOrders() {
        ResponseEntity<java.util.Map<String, String>> cartResponse = cartController.createCart();
        String cartId = cartResponse.getBody().get("id");

        cartController.addOrUpdateItem(cartId, new CartController.ItemRequest("p_1", 1));

        String idempotencyKey = UUID.randomUUID().toString();
        CheckoutController.CheckoutRequest checkoutReq = new CheckoutController.CheckoutRequest(cartId, null);
        
        ResponseEntity<?> firstCheckout = checkoutController.checkout(idempotencyKey, checkoutReq);
        assertEquals(200, firstCheckout.getStatusCode().value());

        ResponseEntity<?> secondCheckout = checkoutController.checkout(idempotencyKey, checkoutReq);
        assertEquals(200, secondCheckout.getStatusCode().value());
        assertEquals(firstCheckout.getBody(), secondCheckout.getBody());

        ResponseEntity<?> failedCheckout = checkoutController.checkout(UUID.randomUUID().toString(), checkoutReq);
        assertEquals(400, failedCheckout.getStatusCode().value());
        assertTrue(failedCheckout.getBody().toString().contains("CART_ALREADY_CHECKED_OUT"));
    }
}