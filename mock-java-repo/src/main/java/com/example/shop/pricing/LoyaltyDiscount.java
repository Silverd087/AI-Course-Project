package com.example.shop.pricing;

import com.example.shop.model.Money;
import com.example.shop.model.Order;
import java.math.BigDecimal;

/**
 * Gives loyalty members a fixed percentage off.
 */
public final class LoyaltyDiscount implements DiscountPolicy {

    private final BigDecimal rate;

    /** @param rate fraction off, for example 0.05 for 5% */
    public LoyaltyDiscount(BigDecimal rate) {
        this.rate = rate;
    }

    @Override
    public Money discountFor(Order order) {
        if (!order.getCustomer().isLoyaltyMember()) {
            return Money.ZERO;
        }
        return order.subtotal().times(rate);
    }
}
