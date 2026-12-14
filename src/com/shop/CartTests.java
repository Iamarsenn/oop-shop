package com.shop;

import com.shop.exception.ItemNotFoundException;
import com.shop.exception.OutOfStockException;
import com.shop.model.FixedDiscount;
import com.shop.model.PercentageDiscount;
import com.shop.model.Product;
import com.shop.service.ShoppingCart;

/**
 * Simple self-made test runner (no JUnit needed).
 * Run this class in IntelliJ to show that the logic works.
 */
public class CartTests {
    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws Exception {
        testAddAndSubtotal();
        testSameProductMergesQuantity();
        testOutOfStock();
        testRemoveMissingItem();
        testUpdateQuantity();
        testPercentageDiscount();
        testFixedDiscountMinimum();
        testTaxAndTotal();
        System.out.println();
        System.out.println("Tests passed: " + passed + ", failed: " + failed);
    }

    private static void check(String name, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("PASS  " + name);
        } else {
            failed++;
            System.out.println("FAIL  " + name);
        }
    }

    private static boolean near(double a, double b) {
        return Math.abs(a - b) < 0.0001;
    }

    private static void testAddAndSubtotal() throws Exception {
        ShoppingCart cart = new ShoppingCart();
        cart.addItem(new Product(1, "Pen", "Stationery", 2.00, 10), 3);
        cart.addItem(new Product(2, "Book", "Stationery", 10.00, 10), 1);
        check("subtotal = 3*2 + 10 = 16", near(cart.getSubtotal(), 16.0));
    }

    private static void testSameProductMergesQuantity() throws Exception {
        ShoppingCart cart = new ShoppingCart();
        Product p = new Product(1, "Pen", "Stationery", 2.00, 10);
        cart.addItem(p, 2);
        cart.addItem(p, 3);
        check("adding same product merges quantity (5)", cart.getTotalQuantity() == 5);
        check("only one cart line", cart.getItems().size() == 1);
    }

    private static void testOutOfStock() throws Exception {
        ShoppingCart cart = new ShoppingCart();
        Product p = new Product(1, "Pen", "Stationery", 2.00, 3);
        boolean thrown = false;
        try {
            cart.addItem(p, 4);
        } catch (OutOfStockException e) {
            thrown = true;
        }
        check("OutOfStockException when quantity > stock", thrown);
    }

    private static void testRemoveMissingItem() {
        ShoppingCart cart = new ShoppingCart();
        boolean thrown = false;
        try {
            cart.removeItem(99);
        } catch (ItemNotFoundException e) {
            thrown = true;
        }
        check("ItemNotFoundException when removing missing item", thrown);
    }

    private static void testUpdateQuantity() throws Exception {
        ShoppingCart cart = new ShoppingCart();
        cart.addItem(new Product(1, "Pen", "Stationery", 2.00, 10), 2);
        cart.updateQuantity(1, 5);
        check("update quantity to 5", cart.getTotalQuantity() == 5);
        cart.updateQuantity(1, 0);
        check("quantity 0 removes the item", cart.isEmpty());
    }

    private static void testPercentageDiscount() throws Exception {
        ShoppingCart cart = new ShoppingCart();
        cart.addItem(new Product(1, "Item", "Misc", 100.00, 5), 1);
        cart.applyDiscount(new PercentageDiscount(10));
        check("10% of 100 = 10", near(cart.getDiscountAmount(), 10.0));
    }

    private static void testFixedDiscountMinimum() throws Exception {
        ShoppingCart cart = new ShoppingCart();
        cart.addItem(new Product(1, "Item", "Misc", 100.00, 5), 1);
        cart.applyDiscount(new FixedDiscount(50, 200));
        check("fixed discount ignored below minimum", near(cart.getDiscountAmount(), 0.0));
        cart.addItem(new Product(2, "Item2", "Misc", 150.00, 5), 1);
        check("fixed discount applied above minimum", near(cart.getDiscountAmount(), 50.0));
    }

    private static void testTaxAndTotal() throws Exception {
        ShoppingCart cart = new ShoppingCart();
        cart.addItem(new Product(1, "Item", "Misc", 100.00, 5), 1);
        cart.applyDiscount(new PercentageDiscount(20));
        // (100 - 20) = 80, tax 8, total 88
        check("total = (100-20)*1.10 = 88", near(cart.getTotal(), 88.0));
    }
}
