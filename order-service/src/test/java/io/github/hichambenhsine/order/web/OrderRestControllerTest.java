package io.github.hichambenhsine.order.web;

import io.github.hichambenhsine.order.clients.InventoryRestClient;
import io.github.hichambenhsine.order.entities.Order;
import io.github.hichambenhsine.order.entities.OrderState;
import io.github.hichambenhsine.order.entities.ProductItem;
import io.github.hichambenhsine.order.model.Product;
import io.github.hichambenhsine.order.repo.OrderRepository;
import io.github.hichambenhsine.order.security.JwtAuthConverter;
import io.github.hichambenhsine.order.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrderRestController.class)
@Import({SecurityConfig.class, JwtAuthConverter.class})
@ActiveProfiles("test")
class OrderRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private OrderRepository orderRepository;

    @MockBean
    private InventoryRestClient inventoryRestClient;

    @Test
    void getOrdersShouldReturn401WhenUnauthenticated() throws Exception {
        mockMvc.perform(get("/api/orders"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getOrdersShouldReturn200ForUserRoleWithEnrichedProducts() throws Exception {
        Order order = Order.builder()
                .id("O01")
                .date(LocalDate.of(2026, 11, 20))
                .state(OrderState.CONFIRMED)
                .build();
        ProductItem item = ProductItem.builder()
                .id("I01")
                .productId("P01")
                .quantity(2)
                .unitPrice(1200.0)
                .order(order)
                .build();
        order.setProductItems(List.of(item));

        when(orderRepository.findAll()).thenReturn(List.of(order));
        when(inventoryRestClient.getProductById("P01"))
                .thenReturn(new Product("P01", "Laptop", 1200.0, 10));

        mockMvc.perform(get("/api/orders")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_user"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("O01"))
                .andExpect(jsonPath("$[0].productItems[0].productId").value("P01"))
                .andExpect(jsonPath("$[0].productItems[0].product.name").value("Laptop"));
    }

    @Test
    void getOrderByIdShouldReturn200ForAdminRole() throws Exception {
        Order order = Order.builder()
                .id("O02")
                .date(LocalDate.of(2026, 11, 21))
                .state(OrderState.PENDING)
                .build();
        ProductItem item = ProductItem.builder()
                .id("I02")
                .productId("P03")
                .quantity(1)
                .unitPrice(250.0)
                .order(order)
                .build();
        order.setProductItems(List.of(item));

        when(orderRepository.findById("O02")).thenReturn(Optional.of(order));
        when(inventoryRestClient.getProductById("P03"))
                .thenReturn(new Product("P03", "Printer", 250.0, 15));

        mockMvc.perform(get("/api/orders/O02")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_admin"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("O02"))
                .andExpect(jsonPath("$.productItems[0].product.name").value("Printer"));
    }
}
