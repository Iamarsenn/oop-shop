package com.shop.model;

/**
 * A product that can be bought in the shop.
 * Encapsulation: all fields are private and exposed through getters.
 */
public class Product {
    private final int id;
    private final String name;
    private final String category;
    private final double price;
    private int stock;

    public Product(int id, String name, String category, double price, int stock) {
        if (price < 0) {
            throw new IllegalArgumentException("Price cannot be negative");
        }
        if (stock < 0) {
            throw new IllegalArgumentException("Stock cannot be negative");
        }
        this.id = id;
        this.name = name;
        this.category = category;
        this.price = price;
        this.stock = stock;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public double getPrice() { return price; }
    public int getStock() { return stock; }

    public void reduceStock(int quantity) {
        if (quantity > stock) {
            throw new IllegalArgumentException("Not enough stock");
        }
        stock -= quantity;
    }

    public void increaseStock(int quantity) {
        stock += quantity;
    }

    @Override
    public String toString() {
        return String.format("%-4d %-22s %-12s $%8.2f  (stock: %d)",
                id, name, category, price, stock);
    }
}
