package com.shop;

import com.shop.exception.ItemNotFoundException;
import com.shop.exception.OutOfStockException;
import com.shop.model.CartItem;
import com.shop.model.Discount;
import com.shop.model.Product;
import com.shop.service.Catalog;
import com.shop.service.CouponService;
import com.shop.service.ReceiptService;
import com.shop.service.ShoppingCart;
import com.shop.util.InputHelper;

import java.io.IOException;
import java.util.List;
import java.util.Scanner;

/**
 * Console application: Online Shopping Cart.
 * Run this class from IntelliJ IDEA (green arrow next to main).
 */
public class Main {
    private static final Catalog catalog = Catalog.createDefault();
    private static final ShoppingCart cart = new ShoppingCart();
    private static final CouponService coupons = new CouponService();
    private static final ReceiptService receipts = new ReceiptService();
    private static int orderCounter = 1;

    public static void main(String[] args) {
        InputHelper input = new InputHelper(new Scanner(System.in));
        System.out.println("=====================================");
        System.out.println("       WELCOME TO OOP SHOP");
        System.out.println("=====================================");
        String name = input.readLine("Enter your name: ");
        if (name.isEmpty()) {
            name = "Guest";
        }

        boolean running = true;
        while (running) {
            printMenu(name);
            int choice = input.readInt("Choose an option: ");
            switch (choice) {
                case 1:
                    showProducts(catalog.getAll());
                    break;
                case 2:
                    searchProducts(input);
                    break;
                case 3:
                    addToCart(input);
                    break;
                case 4:
                    showCart();
                    break;
                case 5:
                    changeQuantity(input);
                    break;
                case 6:
                    removeFromCart(input);
                    break;
                case 7:
                    applyCoupon(input);
                    break;
                case 8:
                    checkout(input, name);
                    break;
                case 9:
                    cart.clear();
                    System.out.println("Cart emptied.");
                    break;
                case 0:
                case -1:
                    running = false;
                    System.out.println("Goodbye, " + name + "!");
                    break;
                default:
                    System.out.println("  ! Invalid option, try again.");
            }
        }
    }

    private static void printMenu(String name) {
        System.out.println();
        System.out.println("---------- MAIN MENU (" + name + ") ----------");
        System.out.println(" 1. View all products");
        System.out.println(" 2. Search products");
        System.out.println(" 3. Add product to cart");
        System.out.println(" 4. View cart");
        System.out.println(" 5. Change item quantity");
        System.out.println(" 6. Remove item from cart");
        System.out.println(" 7. Apply coupon code");
        System.out.println(" 8. Checkout");
        System.out.println(" 9. Empty cart");
        System.out.println(" 0. Exit");
        System.out.println("   Cart: " + cart.getTotalQuantity() + " item(s)");
    }

    private static void showProducts(List<Product> list) {
        if (list.isEmpty()) {
            System.out.println("No products found.");
            return;
        }
        System.out.println();
        System.out.printf("%-4s %-22s %-12s %9s%n", "ID", "Name", "Category", "Price");
        for (Product p : list) {
            System.out.println(p);
        }
    }

    private static void searchProducts(InputHelper input) {
        String keyword = input.readLine("Search for (name or category): ");
        showProducts(catalog.search(keyword));
    }

    private static void addToCart(InputHelper input) {
        int id = input.readInt("Product id: ");
        int qty = input.readInt("Quantity: ");
        try {
            Product p = catalog.findById(id);
            cart.addItem(p, qty);
            System.out.println("Added " + qty + " x " + p.getName() + " to cart.");
        } catch (ItemNotFoundException | OutOfStockException e) {
            System.out.println("  ! " + e.getMessage());
        } catch (IllegalArgumentException e) {
            System.out.println("  ! " + e.getMessage());
        }
    }

    private static void showCart() {
        if (cart.isEmpty()) {
            System.out.println("Your cart is empty.");
            return;
        }
        System.out.println();
        System.out.println("============ YOUR CART ============");
        for (CartItem item : cart.getItemsSortedByPrice()) {
            System.out.println("[" + item.getProduct().getId() + "] " + item);
        }
        System.out.println("-----------------------------------");
        System.out.printf("Subtotal: $%.2f%n", cart.getSubtotal());
        if (cart.getDiscount() != null) {
            System.out.printf("Discount (%s): -$%.2f%n",
                    cart.getDiscount().describe(), cart.getDiscountAmount());
        }
        System.out.printf("Tax (10%%): $%.2f%n", cart.getTax());
        System.out.printf("TOTAL:    $%.2f%n", cart.getTotal());
    }

    private static void changeQuantity(InputHelper input) {
        int id = input.readInt("Product id in cart: ");
        int qty = input.readInt("New quantity (0 removes): ");
        try {
            cart.updateQuantity(id, qty);
            System.out.println("Cart updated.");
        } catch (ItemNotFoundException | OutOfStockException e) {
            System.out.println("  ! " + e.getMessage());
        } catch (IllegalArgumentException e) {
            System.out.println("  ! " + e.getMessage());
        }
    }

    private static void removeFromCart(InputHelper input) {
        int id = input.readInt("Product id to remove: ");
        try {
            cart.removeItem(id);
            System.out.println("Item removed.");
        } catch (ItemNotFoundException e) {
            System.out.println("  ! " + e.getMessage());
        }
    }

    private static void applyCoupon(InputHelper input) {
        String code = input.readLine("Coupon code: ");
        Discount d = coupons.find(code);
        if (d == null) {
            System.out.println("  ! Invalid coupon code.");
        } else {
            cart.applyDiscount(d);
            System.out.println("Coupon applied: " + d.describe());
        }
    }

    private static void checkout(InputHelper input, String name) {
        if (cart.isEmpty()) {
            System.out.println("Your cart is empty - nothing to check out.");
            return;
        }
        showCart();
        String confirm = input.readLine("Confirm order? (y/n): ");
        if (!confirm.equalsIgnoreCase("y")) {
            System.out.println("Checkout cancelled.");
            return;
        }
        // reduce stock in the shop
        for (CartItem item : cart.getItems()) {
            item.getProduct().reduceStock(item.getQuantity());
        }
        String text = receipts.build(cart, name, orderCounter);
        System.out.println();
        System.out.println(text);
        try {
            String file = receipts.save(text, orderCounter);
            System.out.println("Receipt saved to " + file);
        } catch (IOException e) {
            System.out.println("  ! Could not save receipt: " + e.getMessage());
        }
        orderCounter++;
        cart.clear();
    }
}
