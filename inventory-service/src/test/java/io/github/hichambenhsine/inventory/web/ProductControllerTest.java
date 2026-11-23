package io.github.hichambenhsine.inventory.web;

import io.github.hichambenhsine.inventory.entities.Product;
import io.github.hichambenhsine.inventory.repo.ProductRepository;
import io.github.hichambenhsine.inventory.security.JwtAuthConverter;
import io.github.hichambenhsine.inventory.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductController.class)
@Import({SecurityConfig.class, JwtAuthConverter.class})
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ProductRepository productRepository;

    @Test
    void getProductsShouldReturn401WhenUnauthenticated() throws Exception {
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getProductsShouldReturn403ForUserRole() throws Exception {
        mockMvc.perform(get("/api/products")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_user"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void getProductsShouldReturn200ForAdminRole() throws Exception {
        when(productRepository.findAll()).thenReturn(List.of(
                new Product("P01", "Laptop", 1200.0, 10),
                new Product("P02", "Smartphone", 800.0, 25)
        ));

        mockMvc.perform(get("/api/products")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_admin"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("P01"))
                .andExpect(jsonPath("$[1].name").value("Smartphone"));
    }

    @Test
    void getProductByIdShouldReturn200ForUserRole() throws Exception {
        when(productRepository.findById("P01")).thenReturn(Optional.of(new Product("P01", "Laptop", 1200.0, 10)));

        mockMvc.perform(get("/api/products/P01")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_user"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("P01"))
                .andExpect(jsonPath("$.name").value("Laptop"));
    }
}
