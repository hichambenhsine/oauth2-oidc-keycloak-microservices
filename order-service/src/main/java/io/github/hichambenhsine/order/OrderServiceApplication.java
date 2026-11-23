package io.github.hichambenhsine.order;

import io.github.hichambenhsine.order.entities.Order;
import io.github.hichambenhsine.order.entities.OrderState;
import io.github.hichambenhsine.order.entities.ProductItem;
import io.github.hichambenhsine.order.repo.OrderRepository;
import io.github.hichambenhsine.order.repo.ProductItemRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Profile;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@SpringBootApplication
@EnableFeignClients
public class OrderServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(OrderServiceApplication.class, args);
    }

    @Bean
    @Profile("!test")
    CommandLineRunner commandLineRunner(OrderRepository orderRepository, ProductItemRepository productItemRepository) {
        return args -> {
            Order order1 = orderRepository.save(Order.builder()
                    .id("O01")
                    .date(LocalDate.now().minusDays(2))
                    .state(OrderState.CONFIRMED)
                    .build());

            Order order2 = orderRepository.save(Order.builder()
                    .id("O02")
                    .date(LocalDate.now().minusDays(1))
                    .state(OrderState.PENDING)
                    .build());

            List<ProductItem> items = List.of(
                    ProductItem.builder().id(UUID.randomUUID().toString()).productId("P01").quantity(1).unitPrice(1200.0).order(order1).build(),
                    ProductItem.builder().id(UUID.randomUUID().toString()).productId("P02").quantity(2).unitPrice(800.0).order(order1).build(),
                    ProductItem.builder().id(UUID.randomUUID().toString()).productId("P03").quantity(1).unitPrice(250.0).order(order2).build(),
                    ProductItem.builder().id(UUID.randomUUID().toString()).productId("P01").quantity(1).unitPrice(1200.0).order(order2).build()
            );
            productItemRepository.saveAll(items);
        };
    }
}
