package com.rbdip.bookstore.order;

import java.math.BigDecimal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
class OrderConfirmationSender {

    private static final Logger LOG = LoggerFactory.getLogger(OrderConfirmationSender.class);

    void send(Order order, BigDecimal total) {
        // В учебном приложении запись в лог имитирует отправку письма.
        if (LOG.isInfoEnabled()) {
            LOG.info("[email] Dear {}, your order #{} for {} has been placed.",
                    order.getCustomerFullName(), order.getId(), total);
        }
    }
}
