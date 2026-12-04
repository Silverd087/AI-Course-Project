package com.example.shop.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * A customer's order: a list of lines and a status.
 */
public final class Order {

    /** Lifecycle of an order. */
    public enum Status { NEW, PAID, SHIPPED, CANCELLED }

    private final String id;
    private final Customer customer;
    private final List<OrderLine> lines = new ArrayList<>();
    private Status status = Status.NEW;

    /**
     * @param id       order id
     * @param customer who placed the order
     */
    public Order(String id, Customer customer) {
        this.id = Objects.requireNonNull(id);
        this.customer = Objects.requireNonNull(customer);
    }

    /**
     * Adds a line. Only allowed while the order is new.
     *
     * @param line the line to add
     */
    public void addLine(OrderLine line) {
        if (status != Status.NEW) {
            throw new IllegalStateException("Order " + id + " can no longer be changed");
        }
        lines.add(line);
    }

    /** @return the sum of all line totals */
    public Money subtotal() {
        Money sum = Money.ZERO;
        for (OrderLine line : lines) {
            sum = sum.plus(line.total());
        }
        return sum;
    }

    /** @return the order id */
    public String getId() {
        return id;
    }

    /** @return who placed the order */
    public Customer getCustomer() {
        return customer;
    }

    /** @return an unmodifiable view of the lines */
    public List<OrderLine> getLines() {
        return Collections.unmodifiableList(lines);
    }

    /** @return the current status */
    public Status getStatus() {
        return status;
    }

    /** @param status the new status */
    public void setStatus(Status status) {
        this.status = status;
    }
}
