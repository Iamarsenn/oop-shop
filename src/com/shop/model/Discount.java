package com.shop.model;

/**
 * Strategy interface: every discount type calculates how much money
 * is taken off a given cart subtotal. (Abstraction + polymorphism)
 */
public interface Discount {
    /** @return the amount (in money) to subtract from the subtotal */
    double calculate(double subtotal);

    /** @return a short text shown to the user, e.g. "10% off" */
    String describe();
}
