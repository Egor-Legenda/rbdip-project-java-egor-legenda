package com.rbdip.bookstore.order;

import static org.assertj.core.api.Assertions.assertThat;

import com.rbdip.bookstore.product.Product;
import com.rbdip.bookstore.product.ProductRepository;
import com.rbdip.bookstore.reference.AbstractIntegrationTest;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class OrderNormalizationTest extends AbstractIntegrationTest {

    @Autowired
    private OrderService orderService;

    @Autowired
    private ProductRepository products;

    @Test
    void reusesMatchingContactsAndStoresTheSelectedProductId() {
        products.save(new Product("Book", BigDecimal.TEN, "First edition"));
        Product selected = products.save(new Product("Book", BigDecimal.TEN, "Second edition"));
        var items = List.of(new CreateOrderRequest.Item(selected.getId(), 2));
        var request = new CreateOrderRequest("Anna", "Moscow", null, "regular", null, items);

        orderService.createOrder(request);
        orderService.createOrder(request);
        orderService.createOrder(new CreateOrderRequest("Anna", "Moscow", "123", "regular", null, items));

        assertThat(jdbcTemplate.queryForList("""
                SELECT count(*) FROM orders o JOIN customers c ON c.id = o.customer_id
                WHERE c.first_name = 'Anna' AND c.last_name = '' AND c.address = 'Moscow'
                GROUP BY c.id ORDER BY count(*)
                """, Long.class)).containsExactly(1L, 2L);
        assertThat(jdbcTemplate.queryForList("SELECT product_id FROM order_items WHERE quantity = 2", Long.class))
                .hasSize(3).containsOnly(selected.getId());
    }
}
