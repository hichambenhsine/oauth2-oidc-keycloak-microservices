package io.github.hichambenhsine.order.clients;

import io.github.hichambenhsine.order.model.Product;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "inventory-service", url = "${inventory.service.url}")
public interface InventoryRestClient {

    @GetMapping("/api/products/{id}")
    Product getProductById(@PathVariable("id") String id);
}
