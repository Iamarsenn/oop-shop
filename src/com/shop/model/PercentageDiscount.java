package com.shop.model;

/** Takes a percentage off the subtotal, e.g. 10% off. */
public class PercentageDiscount implements Discount {
    private final double percent;

    public PercentageDiscount(double percent) {
        this.percent = percent;
    }

    @Override
    public double calculate(double subtotal) {
        return subtotal * percent / 100.0;
    }

    @Override
    public String describe() {
        return percent + "% off";
    }
}
