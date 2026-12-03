package com.mdtl.appforge.runtime.exception;

import org.springframework.http.HttpStatus;

/**
 * Errors of the public site endpoints with a fixed HTTP status: 401 (missing/bad credentials or member token),
 * 403 (no permission, blocked member) or 429 (rate limit). Handled by GlobalExceptionHandler.
 */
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

    public static PublicAccessException tooManyRequests(String message) {
        return new PublicAccessException(HttpStatus.TOO_MANY_REQUESTS, message);
    }

    public HttpStatus getStatus() {
        return status;
    }
}
