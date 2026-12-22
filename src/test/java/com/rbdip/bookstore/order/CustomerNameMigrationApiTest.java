package com.rbdip.bookstore.order;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "spring.flyway.target=5")
class CustomerNameMigrationApiTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withStartupTimeout(Duration.ofMinutes(3));

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired
    private TestRestTemplate api;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void ordersRemainAvailableDuringContract() throws Exception {
        Long product = jdbc.queryForObject("INSERT INTO products(name, price) VALUES ('Book', 10) RETURNING id",
                Long.class);
        // Старый клиент записывает только full_name. Новый должен найти ту же запись.
        jdbc.update("INSERT INTO customers(full_name, address) VALUES ('Anna de Vries', 'Moscow')");
        createOrder(product, "Anna de Vries");
        createOrder(product, "Иван");
        assertThat(jdbc.queryForList("SELECT full_name FROM customers ORDER BY id", String.class))
                .containsExactly("Anna de Vries", "Иван");

        var ready = new CountDownLatch(2);
        var running = new AtomicBoolean(true);
        var contract = Flyway.configure().dataSource(jdbc.getDataSource()).target("6").load();
        try (var pool = Executors.newFixedThreadPool(2)) {
            var first = pool.submit(() -> readOrders(ready, running));
            var second = pool.submit(() -> readOrders(ready, running));
            try {
                assertThat(ready.await(60, TimeUnit.SECONDS)).isTrue();
                assertThat(contract.migrate().migrationsExecuted).isEqualTo(1);
            } finally {
                running.set(false);
            }
            assertThat(first.get()).isPositive();
            assertThat(second.get()).isPositive();
        }

        createOrder(product, "Anna de Vries");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM customers", Integer.class)).isEqualTo(2);
        assertThat(api.getForObject("/orders", JsonNode.class).findValuesAsText("customerFullName"))
                .containsExactlyInAnyOrder("Anna de Vries", "Иван", "Anna de Vries");
    }

    private int readOrders(CountDownLatch ready, AtomicBoolean running) {
        checkOrders();
        ready.countDown();
        int count = 0;
        do {
            checkOrders();
            count++;
        } while (running.get());
        return count;
    }

    private void checkOrders() {
        var response = api.getForEntity("/orders", JsonNode.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().findValuesAsText("customerFullName"))
                .containsExactlyInAnyOrder("Anna de Vries", "Иван");
    }

    private void createOrder(Long productId, String name) {
        var request = new CreateOrderRequest(name, "Moscow", null, "regular", null,
                List.of(new CreateOrderRequest.Item(productId, 1)));
        assertThat(api.postForEntity("/orders", request, String.class).getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }
}
