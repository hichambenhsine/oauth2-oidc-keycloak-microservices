package io.github.hichambenhsine.inventory.web;

import io.github.hichambenhsine.inventory.entities.Product;
import io.github.hichambenhsine.inventory.repo.ProductRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ProductController {

    private final ProductRepository productRepository;

    public ProductController(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @GetMapping("/products")
    @PreAuthorize("hasRole('admin')")
    public List<Product> getProducts() {
        return productRepository.findAll();
    }

    @GetMapping("/products/{id}")
    @PreAuthorize("hasAnyRole('user', 'admin')")
    public Product getProductById(@PathVariable String id) {
        return productRepository.findById(id).orElseThrow();
    }
}
