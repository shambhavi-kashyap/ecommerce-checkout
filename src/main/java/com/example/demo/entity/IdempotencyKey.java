package com.example.demo.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "idempotency_keys")
public class IdempotencyKey {
    @Id
    private String id;
    
    @Column(columnDefinition = "TEXT")
    private String responseBody;
    
    private Integer statusCode;

    public IdempotencyKey() {}
    public IdempotencyKey(String id, String responseBody, Integer statusCode) {
        this.id = id;
        this.responseBody = responseBody;
        this.statusCode = statusCode;
    }

    public String getResponseBody() { return responseBody; }
    public Integer getStatusCode() { return statusCode; }
}