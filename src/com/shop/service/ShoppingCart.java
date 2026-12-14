package com.shop.service;

import com.shop.exception.ItemNotFoundException;
import com.shop.exception.OutOfStockException;
import com.shop.model.CartItem;
import com.shop.model.Discount;
import com.shop.model.Product;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The shopping cart. Stores CartItems in a LinkedHashMap (key = product id)
 * so items keep the order they were added and look-up is fast.
 */
public class ShoppingCart {
    public static final double TAX_RATE = 0.10; // 10% tax

    private final Map<Integer, CartItem> items = new LinkedHashMap<>();
    private Discount discount; // may be null (no coupon applied)

    /** Adds a product. If it is already in the cart the quantity is increased. */
    public void addItem(Product product, int quantity) throws OutOfStockException {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be at least 1");
        }
        CartItem existing = items.get(product.getId());
        int alreadyInCart = (existing == null) ? 0 : existing.getQuantity();
        if (alreadyInCart + quantity > product.getStock()) {
            throw new OutOfStockException("Only " + product.getStock()
                    + " of '" + product.getName() + "' in stock (you have "
                    + alreadyInCart + " in your cart).");
        }
        if (existing == null) {
            items.put(product.getId(), new CartItem(product, quantity));
        } else {
            existing.setQuantity(alreadyInCart + quantity);
        }
    }

    public void removeItem(int productId) throws ItemNotFoundException {
        if (items.remove(productId) == null) {
            throw new ItemNotFoundException("Product " + productId + " is not in your cart");
        }
    }

    /** Changes the quantity of an item. A quantity of 0 removes it. */
    public void updateQuantity(int productId, int newQuantity)
            throws ItemNotFoundException, OutOfStockException {
        CartItem item = items.get(productId);
        if (item == null) {
            throw new ItemNotFoundException("Product " + productId + " is not in your cart");
        }
        if (newQuantity < 0) {
            throw new IllegalArgumentException("Quantity cannot be negative");
        }
        if (newQuantity == 0) {
            items.remove(productId);
            return;
        }
        if (newQuantity > item.getProduct().getStock()) {
            throw new OutOfStockException("Only " + item.getProduct().getStock()
                    + " of '" + item.getProduct().getName() + "' in stock.");
        }
        item.setQuantity(newQuantity);
    }

    public void clear() {
        items.clear();
        discount = null;
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    public List<CartItem> getItems() {
        return new ArrayList<>(items.values());
    }

    public int getTotalQuantity() {
        int total = 0;
        for (CartItem item : items.values()) {
            total += item.getQuantity();
        }
        return total;
    }

    public void applyDiscount(Discount discount) {
        this.discount = discount;
    }

    public Discount getDiscount() {
        return discount;
    }

    public double getSubtotal() {
        double sum = 0;
        for (CartItem item : items.values()) {
            sum += item.getSubtotal();
        }
        return sum;
    }

    public double getDiscountAmount() {
        if (discount == null) {
            return 0;
        }
        return discount.calculate(getSubtotal());
    }

    public double getTax() {
        return (getSubtotal() - getDiscountAmount()) * TAX_RATE;
    }

    public double getTotal() {
        return getSubtotal() - getDiscountAmount() + getTax();
    }

    /** Sorts the cart items by subtotal, highest first (returns a new list). */
    public List<CartItem> getItemsSortedByPrice() {
        List<CartItem> sorted = getItems();
        sorted.sort((a, b) -> Double.compare(b.getSubtotal(), a.getSubtotal()));
        return sorted;
    }
}
