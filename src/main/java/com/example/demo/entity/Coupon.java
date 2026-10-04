package com.example.demo.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "coupons")
public class Coupon {
    @Id
    private String code;
    
    @Column(unique = true)
    private Integer milestone;
    
    private Integer discountPct;
    private String status = "AVAILABLE"; // ACTIVE or REDEEMED
    private String redeemedOrderId;

    public Coupon() {}
    public Coupon(String code, Integer milestone, Integer discountPct) {
        this.code = code;
        this.milestone = milestone;
        this.discountPct = discountPct;
    }

    public String getCode() { return code; }
    
    public Integer getMilestone() { return milestone; } 
    
    public Integer getDiscountPct() { return discountPct; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public void setRedeemedOrderId(String redeemedOrderId) { this.redeemedOrderId = redeemedOrderId; }
}