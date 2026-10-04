package com.example.demo.config;

import com.example.demo.entity.Product;
import com.example.demo.repository.ProductRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DataLoader {

    @Bean
    CommandLineRunner initDatabase(ProductRepository repository) {
        return args -> {
            repository.save(new Product("p_1", "Ergonomic Keyboard", 12900, 50));
            repository.save(new Product("p_2", "Wireless Mouse", 4999, 200));
            repository.save(new Product("p_3", "USB-C Hub", 3500, 100));
            repository.save(new Product("p_4", "Monitor Stand", 8500, 30));
            
            repository.save(new Product("p_5", "Limited Edition Keycap Set", 2500, 2)); 
        };
    }
}