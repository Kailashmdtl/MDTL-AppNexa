package com.mdtl.appforge.identity.exception;

/** Wrong credentials, disabled account or missing token. Mapped to 401. */
public class AuthenticationFailedException extends RuntimeException {
    public AuthenticationFailedException(String message) {
        super(message);
    }
}
