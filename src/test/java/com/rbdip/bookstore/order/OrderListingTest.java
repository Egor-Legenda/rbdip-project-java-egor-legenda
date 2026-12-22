package com.rbdip.bookstore.order;

import static org.assertj.core.api.Assertions.assertThat;

import com.rbdip.bookstore.product.Product;
import com.rbdip.bookstore.product.ProductRepository;
import com.rbdip.bookstore.reference.AbstractIntegrationTest;
import jakarta.persistence.EntityManagerFactory;
import java.math.BigDecimal;
import java.util.List;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;

class OrderListingTest extends AbstractIntegrationTest {

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Autowired
    private ProductRepository products;

    @Autowired
    private OrderService orders;

    @Test
    void loadsAllOrdersAndTheirOwnItemsInOneQuery() {
        Long book = products.save(new Product("Book", BigDecimal.TEN, null)).getId();
        Long guide = products.save(new Product("Guide", BigDecimal.ONE, null)).getId();
        Order first = orders.createOrder(new CreateOrderRequest("Anna Lee", "Moscow", null, null, null,
                List.of(new CreateOrderRequest.Item(book, 2), new CreateOrderRequest.Item(guide, 1))));
        Order second = orders.createOrder(new CreateOrderRequest("Ivan", "Kazan", null, null, null,
                List.of(new CreateOrderRequest.Item(book, 3))));

        var stats = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        stats.clear();
        var response = restTemplate.getForEntity("/orders", OrderResponse[].class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsExactly(
                new OrderResponse(first.getId(), "Anna Lee", "new",
                        List.of(new OrderResponse.Item("Book", 2), new OrderResponse.Item("Guide", 1))),
                new OrderResponse(second.getId(), "Ivan", "new", List.of(new OrderResponse.Item("Book", 3))));
        assertThat(stats.getPrepareStatementCount()).isEqualTo(1);
    }
}
