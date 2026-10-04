package com.example.demo.repository;
import com.example.demo.entity.IdempotencyKey;
import org.springframework.data.jpa.repository.JpaRepository;
public interface IdempotencyKeyRepository extends JpaRepository<IdempotencyKey, String> {}