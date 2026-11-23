package io.github.hichambenhsine.order.repo;

import io.github.hichambenhsine.order.entities.Order;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<Order, String> {
}
