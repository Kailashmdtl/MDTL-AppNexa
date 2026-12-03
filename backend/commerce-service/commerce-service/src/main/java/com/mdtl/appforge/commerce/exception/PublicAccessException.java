package com.mdtl.appforge.commerce.exception;

import org.springframework.http.HttpStatus;

/** Public endpoint errors with a fixed status: 401 (bad/missing member or cart token) or 403. */
public class PublicAccessException extends RuntimeException {

    private final HttpStatus status;

    public PublicAccessException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public static PublicAccessException unauthorized(String message) {
        return new PublicAccessException(HttpStatus.UNAUTHORIZED, message);
    }

    public static PublicAccessException forbidden(String message) {
        return new PublicAccessException(HttpStatus.FORBIDDEN, message);
    }

    public HttpStatus getStatus() {
        return status;
    }
}
