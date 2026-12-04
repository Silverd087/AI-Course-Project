package com.example.shop.model;

import java.util.Objects;

/**
 * A product that can be ordered.
 */
public final class Product {

    private final String sku;
    private final String name;
    private final Money price;

    /**
     * @param sku   stock keeping unit, unique per product
     * @param name  display name
     * @param price unit price
     */
    public Product(String sku, String name, Money price) {
        this.sku = Objects.requireNonNull(sku);
        this.name = Objects.requireNonNull(name);
        this.price = Objects.requireNonNull(price);
    }

    /** @return the stock keeping unit */
    public String getSku() {
        return sku;
    }

    /** @return the display name */
    public String getName() {
        return name;
    }

    /** @return the unit price */
    public Money getPrice() {
        return price;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Product && sku.equals(((Product) o).sku);
    }

    @Override
    public int hashCode() {
        return sku.hashCode();
    }
}
