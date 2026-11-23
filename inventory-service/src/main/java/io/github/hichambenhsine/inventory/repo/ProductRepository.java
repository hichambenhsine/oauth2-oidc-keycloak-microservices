package io.github.hichambenhsine.inventory.repo;

import io.github.hichambenhsine.inventory.entities.Product;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, String> {
}
