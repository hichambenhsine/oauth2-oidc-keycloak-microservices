package io.github.hichambenhsine.inventory;

import io.github.hichambenhsine.inventory.entities.Product;
import io.github.hichambenhsine.inventory.repo.ProductRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Profile;

@SpringBootApplication
public class InventoryServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(InventoryServiceApplication.class, args);
    }

    @Bean
    @Profile("!test")
    CommandLineRunner commandLineRunner(ProductRepository productRepository) {
        return args -> {
            productRepository.save(Product.builder().id("P01").name("Laptop").price(1200.0).quantity(10).build());
            productRepository.save(Product.builder().id("P02").name("Smartphone").price(800.0).quantity(25).build());
            productRepository.save(Product.builder().id("P03").name("Printer").price(250.0).quantity(15).build());
            productRepository.save(Product.builder().id("P04").name("Monitor").price(350.0).quantity(20).build());
        };
    }
}
