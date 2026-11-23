package io.github.hichambenhsine.order.web;

import io.github.hichambenhsine.order.clients.InventoryRestClient;
import io.github.hichambenhsine.order.entities.Order;
import io.github.hichambenhsine.order.repo.OrderRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class OrderRestController {

    private final OrderRepository orderRepository;
    private final InventoryRestClient inventoryRestClient;

    public OrderRestController(OrderRepository orderRepository, InventoryRestClient inventoryRestClient) {
        this.orderRepository = orderRepository;
        this.inventoryRestClient = inventoryRestClient;
    }

    @GetMapping("/orders")
    @PreAuthorize("hasAnyRole('user', 'admin')")
    public List<Order> getOrders() {
        List<Order> orders = orderRepository.findAll();
        orders.forEach(this::enrichWithProducts);
        return orders;
    }

    @GetMapping("/orders/{id}")
    @PreAuthorize("hasAnyRole('user', 'admin')")
    public Order getOrderById(@PathVariable String id) {
        Order order = orderRepository.findById(id).orElseThrow();
        enrichWithProducts(order);
        return order;
    }

    private void enrichWithProducts(Order order) {
        order.getProductItems().forEach(item -> {
            item.setProduct(inventoryRestClient.getProductById(item.getProductId()));
        });
    }
}
