package com.shop.service;

import com.shop.model.CartItem;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Builds a text receipt and saves it to a file (file I/O). */
public class ReceiptService {
    private static final String LINE = "------------------------------------------------------";

    public String build(ShoppingCart cart, String customerName, int orderNumber) {
        StringBuilder sb = new StringBuilder();
        String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        sb.append(LINE).append("\n");
        sb.append("               OOP SHOP - RECEIPT\n");
        sb.append(LINE).append("\n");
        sb.append("Order #").append(orderNumber).append("\n");
        sb.append("Customer: ").append(customerName).append("\n");
        sb.append("Date: ").append(time).append("\n");
        sb.append(LINE).append("\n");
        for (CartItem item : cart.getItems()) {
            sb.append(item).append("\n");
        }
        sb.append(LINE).append("\n");
        sb.append(String.format("%-30s $%10.2f%n", "Subtotal:", cart.getSubtotal()));
        if (cart.getDiscount() != null) {
            sb.append(String.format("%-30s -$%9.2f%n",
                    "Discount (" + cart.getDiscount().describe() + "):", cart.getDiscountAmount()));
        }
        sb.append(String.format("%-30s $%10.2f%n",
                "Tax (" + (int) (ShoppingCart.TAX_RATE * 100) + "%):", cart.getTax()));
        sb.append(String.format("%-30s $%10.2f%n", "TOTAL:", cart.getTotal()));
        sb.append(LINE).append("\n");
        sb.append("Thank you for shopping with us!\n");
        return sb.toString();
    }

    /** Saves the receipt to receipts/order_N.txt; returns the file name. */
    public String save(String receiptText, int orderNumber) throws IOException {
        java.io.File dir = new java.io.File("receipts");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        String fileName = "receipts/order_" + orderNumber + ".txt";
        try (PrintWriter out = new PrintWriter(new FileWriter(fileName))) {
            out.print(receiptText);
        }
        return fileName;
    }
}
