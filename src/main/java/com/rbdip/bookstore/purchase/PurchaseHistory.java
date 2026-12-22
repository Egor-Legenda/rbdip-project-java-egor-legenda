package com.rbdip.bookstore.purchase;

public interface PurchaseHistory {

    boolean hasMatchingPurchase(Long productId, String customerName);
}
