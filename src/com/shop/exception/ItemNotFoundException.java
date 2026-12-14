package com.shop.exception;

/** Thrown when a product or cart item with a given id does not exist. */
public class ItemNotFoundException extends Exception {
    public ItemNotFoundException(String message) {
        super(message);
    }
}
