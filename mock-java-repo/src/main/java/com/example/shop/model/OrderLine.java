package com.example.shop.model;

import java.math.BigDecimal;

/**
 * One product and quantity within an order.
 */
public final class OrderLine {

    private final Product product;
    private final int quantity;

    /**
     * @param product  the product ordered
     * @param quantity how many units, at least 1
     */
    public OrderLine(Product product, int quantity) {
        if (quantity < 1) {
            throw new IllegalArgumentException("Quantity must be at least 1");
        }
        this.product = product;
        this.quantity = quantity;
    }

    /** @return the product ordered */
    public Product getProduct() {
        return product;
    }

    /** @return the number of units */
    public int getQuantity() {
        return quantity;
    }

    /** @return unit price times quantity */
    public Money total() {
        return product.getPrice().times(BigDecimal.valueOf(quantity));
    }
}
