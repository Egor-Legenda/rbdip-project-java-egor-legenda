package com.rbdip.bookstore.order;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    private final OrderValidator validator;
    private final PricingCalculator pricingCalculator;
    private final OrderWriter writer;
    private final OrderConfirmationSender confirmationSender;

    public OrderService(
            OrderValidator validator,
            PricingCalculator pricingCalculator,
            OrderWriter writer,
            OrderConfirmationSender confirmationSender) {
        this.validator = validator;
        this.pricingCalculator = pricingCalculator;
        this.writer = writer;
        this.confirmationSender = confirmationSender;
    }

    @Transactional
    public Order createOrder(CreateOrderRequest request) {
        List<OrderLine> lines = validator.validateAndResolve(request);
        BigDecimal total = pricingCalculator.calculateOrderTotal(
                lines.stream().map(OrderLine::toLineItem).toList(), request.customerType(), request.couponCode());
        Order order = writer.save(request, lines);
        confirmationSender.send(order, total);
        return order;
    }
}
