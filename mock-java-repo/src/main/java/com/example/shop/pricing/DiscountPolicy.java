package com.example.shop.pricing;

import com.example.shop.model.Money;
import com.example.shop.model.Order;

/**
 * Decides how much discount an order gets.
 */
public interface DiscountPolicy {

    /**
     * @param order the order to price
     * @return the discount amount, never negative
     */
    Money discountFor(Order order);
}
