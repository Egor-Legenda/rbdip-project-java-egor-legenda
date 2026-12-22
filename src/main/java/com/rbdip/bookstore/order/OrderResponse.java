package com.rbdip.bookstore.order;

import java.util.List;

public record OrderResponse(Long id, String customerFullName, String status, List<Item> items) {

    public record Item(String productName, int quantity) {
    }

    static OrderResponse from(Order order) {
        List<Item> items = order.getItems().stream()
                .map(item -> new Item(item.getProductName(), item.getQuantity()))
                .toList();
        return new OrderResponse(order.getId(), order.getCustomerFullName(), order.getStatus(), items);
    }
}
