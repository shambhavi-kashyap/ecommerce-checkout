package com.example.demo.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "order_lines")
public class OrderLine {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    private String orderId;
    private String productId;
    private String productName;
    private Integer quantity;
    private Integer unitPriceCents;
    private Integer lineTotalCents;

    public OrderLine() {}
    public OrderLine(String orderId, String productId, String productName, Integer quantity, Integer unitPrice, Integer lineTotal) {
        this.orderId = orderId;
        this.productId = productId;
        this.productName = productName;
        this.quantity = quantity;
        this.unitPriceCents = unitPrice;
        this.lineTotalCents = lineTotal;
    }
    
    public String getProductId() { return productId; }
    public Integer getQuantity() { return quantity; }
}