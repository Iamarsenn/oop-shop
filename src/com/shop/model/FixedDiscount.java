package com.shop.model;

/** Takes a fixed amount off, but only if the subtotal reaches a minimum. */
public class FixedDiscount implements Discount {
    private final double amount;
    private final double minimumSpend;

    public FixedDiscount(double amount, double minimumSpend) {
        this.amount = amount;
        this.minimumSpend = minimumSpend;
    }

    @Override
    public double calculate(double subtotal) {
        if (subtotal < minimumSpend) {
            return 0;
        }
        return Math.min(amount, subtotal);
    }

    @Override
    public String describe() {
        return "$" + amount + " off orders over $" + minimumSpend;
    }
}
