package com.rbdip.bookstore.order;

import com.rbdip.bookstore.purchase.PurchaseHistory;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

interface OrderItemRepository extends Repository<OrderItem, Long>, PurchaseHistory {

    @Override
    @Query(value = """
            SELECT EXISTS (
                SELECT 1
                FROM order_items i
                JOIN orders o ON o.id = i.order_id
                JOIN customers c ON c.id = o.customer_id
                WHERE i.product_id = ?1
                  AND concat_ws(' ', c.first_name, nullif(c.last_name, '')) = ?2
            )
            """, nativeQuery = true)
    boolean hasMatchingPurchase(Long productId, String customerName);
}
