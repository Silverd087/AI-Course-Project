package com.example.shop.model;

import java.util.Objects;

/**
 * A registered customer.
 */
public final class Customer {

    private final String id;
    private final String email;
    private final String country;
    private final boolean loyaltyMember;

    /**
     * @param id            customer id
     * @param email         contact address
     * @param country       ISO 3166 country code, used for tax and shipping
     * @param loyaltyMember whether the customer is in the loyalty programme
     */
    public Customer(String id, String email, String country, boolean loyaltyMember) {
        this.id = Objects.requireNonNull(id);
        this.email = Objects.requireNonNull(email);
        this.country = Objects.requireNonNull(country);
        this.loyaltyMember = loyaltyMember;
    }

    /** @return the customer id */
    public String getId() {
        return id;
    }

    /** @return the contact address */
    public String getEmail() {
        return email;
    }

    /** @return the ISO 3166 country code */
    public String getCountry() {
        return country;
    }

    /** @return true if the customer is in the loyalty programme */
    public boolean isLoyaltyMember() {
        return loyaltyMember;
    }
}
