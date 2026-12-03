package com.mdtl.appforge.booking.exception;

/** Missing or invalid site-member token (401). */
public class UnauthorizedException extends RuntimeException {
    public UnauthorizedException(String message) {
        super(message);
    }
}
