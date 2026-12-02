package com.stockman.dao;

/** A business-rule failure whose message is safe to show to the user. */
public class OrderException extends Exception {
    public OrderException(String message) {
        super(message);
    }
}
