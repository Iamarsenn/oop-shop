package com.shop.service;

import com.shop.model.Discount;
import com.shop.model.FixedDiscount;
import com.shop.model.PercentageDiscount;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Looks up discount coupons by code. */
public class CouponService {
    // LinkedHashMap keeps the coupons in the order they were added (for the coupons page)
    private final Map<String, Discount> coupons = new LinkedHashMap<>();

    public CouponService() {
        coupons.put("SAVE10", new PercentageDiscount(10));
        coupons.put("STUDENT20", new PercentageDiscount(20));
        coupons.put("FLAT5", new FixedDiscount(5, 10));
    }

    /** @return the discount, or null if the code is not valid */
    public Discount find(String code) {
        return coupons.get(code.trim().toUpperCase());
    }

    /** @return all coupons (read-only) */
    public Map<String, Discount> getAll() {
        return Collections.unmodifiableMap(coupons);
    }
}
