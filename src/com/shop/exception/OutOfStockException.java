package com.shop.exception;

/** Thrown when the customer asks for more items than the shop has. */
public class OutOfStockException extends Exception {
    public OutOfStockException(String message) {
        super(message);
    }
}
