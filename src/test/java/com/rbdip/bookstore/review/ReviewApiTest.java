package com.rbdip.bookstore.review;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.rbdip.bookstore.product.Product;
import com.rbdip.bookstore.product.ProductRepository;
import com.rbdip.bookstore.purchase.PurchaseHistory;
import com.rbdip.bookstore.reference.AbstractIntegrationTest;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;

class ReviewApiTest extends AbstractIntegrationTest {

    @Autowired
    private ProductRepository products;

    @Autowired
    private PurchaseHistory purchases;

    @Test
    void purchaseHistoryMatchesBothProductAndCustomer() {
        Long book = products.save(new Product("Book", BigDecimal.TEN, null)).getId();
        Long guide = products.save(new Product("Guide", BigDecimal.ONE, null)).getId();
        var order = Map.of("customerFullName", "Anna de Vries", "customerAddress", "Moscow",
                "items", List.of(Map.of("productId", book, "quantity", 1)));
        assertThat(restTemplate.postForEntity("/orders", order, String.class).getStatusCode())
                .isEqualTo(HttpStatus.CREATED);

        assertThat(purchases.hasMatchingPurchase(book, "Anna de Vries")).isTrue();
        assertThat(purchases.hasMatchingPurchase(guide, "Anna de Vries")).isFalse();
        assertThat(purchases.hasMatchingPurchase(book, "Ivan")).isFalse();
    }

    @Test
    void acceptsNamedAndAnonymousReviewsWithoutPurchase() {
        Long product = products.save(new Product("Book", BigDecimal.TEN, null)).getId();
        String path = "/products/" + product + "/reviews";
        var named = Map.of("authorName", "Anna", "rating", 5, "comment", "Great");
        assertThat(restTemplate.postForEntity(path, named, String.class).getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(restTemplate.postForEntity(path, Map.of("rating", 4), String.class).getStatusCode())
                .isEqualTo(HttpStatus.CREATED);

        JsonNode reviews = restTemplate.getForObject(path, JsonNode.class);
        assertThat(reviews.findValuesAsText("authorName")).containsExactlyInAnyOrder("Anna", "anonymous");
        assertThat(reviews.findValuesAsText("comment")).containsExactlyInAnyOrder("Great", "");
        assertThat(reviews.findValuesAsText("rating")).containsExactlyInAnyOrder("5", "4");
    }
}
