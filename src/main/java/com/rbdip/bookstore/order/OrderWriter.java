package com.rbdip.bookstore.order;

import java.util.List;
import org.springframework.stereotype.Component;

@Component
class OrderWriter {

    private final OrderRepository orderRepository;
    private final CustomerRepository customerRepository;

    OrderWriter(OrderRepository orderRepository, CustomerRepository customerRepository) {
        this.orderRepository = orderRepository;
        this.customerRepository = customerRepository;
    }

    Order save(CreateOrderRequest request, List<OrderLine> lines) {
        Customer customer = customerRepository.getOrCreate(
                request.customerFullName(), request.customerAddress(), request.customerPhone());
        Order order = new Order(customer, "new");
        lines.forEach(line -> order.addItem(line.product(), line.quantity()));
        return orderRepository.save(order);
    }
}
