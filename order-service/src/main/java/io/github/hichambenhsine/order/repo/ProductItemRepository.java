package io.github.hichambenhsine.order.repo;

import io.github.hichambenhsine.order.entities.ProductItem;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductItemRepository extends JpaRepository<ProductItem, String> {
}
