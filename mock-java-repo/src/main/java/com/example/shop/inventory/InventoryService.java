package com.example.shop.inventory;

import com.example.shop.model.OrderLine;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Keeps stock levels per product and reserves stock for orders.
 */
public class InventoryService {

    private final Map<String, Integer> stock = new HashMap<>();

    /**
     * Sets the stock level of a product.
     *
     * @param sku      the product
     * @param quantity units in stock
     */
    public void setStock(String sku, int quantity) {
        stock.put(sku, quantity);
    }

    /**
     * @param sku the product
     * @return units in stock, 0 if unknown
     */
    public int available(String sku) {
        return stock.getOrDefault(sku, 0);
    }

    /**
     * Reserves stock for all lines, or for none if any line is short.
     *
     * @param lines the order lines
     * @return true if everything was reserved
     */
    public synchronized boolean reserve(List<OrderLine> lines) {
        for (OrderLine line : lines) {
            if (available(line.getProduct().getSku()) < line.getQuantity()) {
                return false;
            }
        }
        for (OrderLine line : lines) {
            stock.merge(line.getProduct().getSku(), -line.getQuantity(), Integer::sum);
        }
        return true;
    }
}
