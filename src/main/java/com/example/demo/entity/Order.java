package com.example.demo.entity;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "orders")
public class Order {
    @Id
    private String id = UUID.randomUUID().toString();
    
    @Column(unique = true)
    private String cartId;
    
    private Integer grossCents;
    private Integer discountCents;
    private Integer netCents;

    public Order() {}
    public Order(String cartId, Integer gross, Integer discount, Integer net) {
        this.cartId = cartId;
        this.grossCents = gross;
        this.discountCents = discount;
        this.netCents = net;
    }

    public String getId() { return id; }
    public String getCartId() { return cartId; }
    public Integer getGrossCents() { return grossCents; }
    public Integer getDiscountCents() { return discountCents; }
    public Integer getNetCents() { return netCents; }
}