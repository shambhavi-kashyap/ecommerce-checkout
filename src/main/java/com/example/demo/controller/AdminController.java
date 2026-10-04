package com.example.demo.controller;

import com.example.demo.entity.Coupon;
import com.example.demo.entity.Order;
import com.example.demo.entity.OrderLine;
import com.example.demo.repository.CouponRepository;
import com.example.demo.repository.OrderLineRepository;
import com.example.demo.repository.OrderRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/admin")
public class AdminController {

    private final OrderRepository orderRepository;
    private final OrderLineRepository orderLineRepository;
    private final CouponRepository couponRepository;

    private static final int REWARD_N_ORDERS = 5;
    private static final int REWARD_DISCOUNT_PCT = 10;

    public AdminController(OrderRepository orderRepository, OrderLineRepository orderLineRepository, CouponRepository couponRepository) {
        this.orderRepository = orderRepository;
        this.orderLineRepository = orderLineRepository;
        this.couponRepository = couponRepository;
    }

    private boolean isNotAdmin(String authHeader) {
        return !"true".equals(authHeader);
    }

    @PostMapping("/generate-coupon")
    public ResponseEntity<?> generateCoupon(@RequestHeader(value = "x-admin", defaultValue = "false") String adminHeader) {
        if (isNotAdmin(adminHeader)) return ResponseEntity.status(403).body(Map.of("error", "Unauthorized"));

        long totalOrders = orderRepository.count();
        int currentMilestone = (int) (totalOrders / REWARD_N_ORDERS);

        if (currentMilestone == 0) {
            return ResponseEntity.badRequest().body(Map.of("error_code", "MILESTONE_NOT_REACHED"));
        }

        boolean alreadyGenerated = couponRepository.findAll().stream()
                .anyMatch(c -> c.getMilestone().equals(currentMilestone));
        
        if (alreadyGenerated) {
            return ResponseEntity.badRequest().body(Map.of("error_code", "COUPON_ALREADY_GENERATED"));
        }

        String code = "REWARD-" + currentMilestone + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        Coupon coupon = new Coupon(code, currentMilestone, REWARD_DISCOUNT_PCT);
        couponRepository.save(coupon);

        return ResponseEntity.status(201).body(Map.of("coupon_code", code));
    }

    @GetMapping("/report")
    public ResponseEntity<?> getReport(@RequestHeader(value = "x-admin", defaultValue = "false") String adminHeader) {
        if (isNotAdmin(adminHeader)) return ResponseEntity.status(403).body(Map.of("error", "Unauthorized"));

        List<Order> orders = orderRepository.findAll();
        long gross = orders.stream().mapToLong(Order::getGrossCents).sum();
        long discounts = orders.stream().mapToLong(Order::getDiscountCents).sum();
        long net = orders.stream().mapToLong(Order::getNetCents).sum();

        List<OrderLine> lines = orderLineRepository.findAll();
        Map<String, Long> productsSold = lines.stream()
                .collect(Collectors.groupingBy(OrderLine::getProductId, Collectors.summingLong(OrderLine::getQuantity)));

        List<Coupon> coupons = couponRepository.findAll();
        long totalGenerated = coupons.size();
        long available = coupons.stream().filter(c -> "AVAILABLE".equals(c.getStatus())).count();
        long redeemed = coupons.stream().filter(c -> "REDEEMED".equals(c.getStatus())).count();

        Map<String, Object> report = new HashMap<>();
        report.put("total_orders", orders.size());
        report.put("revenue", Map.of("gross_cents", gross, "total_discounts_cents", discounts, "net_cents", net));
        report.put("products_sold", productsSold);
        report.put("coupons", Map.of("total_generated", totalGenerated, "available", available, "redeemed", redeemed));

        return ResponseEntity.ok(report);
    }
}