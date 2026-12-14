package com.shop.model;

/**
 * One line in the cart: a product together with the quantity chosen.
 */
public class CartItem {
    private final Product product;
    private int quantity;

    public CartItem(Product product, int quantity) {
        this.product = product;
        this.quantity = quantity;
    }

    public Product getProduct() { return product; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    public double getSubtotal() {
        return product.getPrice() * quantity;
    }

    @Override
    public String toString() {
        return String.format("%-22s x%-3d @ $%7.2f = $%8.2f",
                product.getName(), quantity, product.getPrice(), getSubtotal());
    }
}
