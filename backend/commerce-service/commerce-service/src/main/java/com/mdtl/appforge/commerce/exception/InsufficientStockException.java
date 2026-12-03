package com.mdtl.appforge.commerce.exception;

/** Not enough stock for a cart line (HTTP 409). */
public class InsufficientStockException extends RuntimeException {
    public InsufficientStockException(String message) {
        super(message);
    }
}
