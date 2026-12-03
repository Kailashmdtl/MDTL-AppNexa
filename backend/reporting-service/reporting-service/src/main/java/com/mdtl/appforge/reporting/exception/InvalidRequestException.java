package com.mdtl.appforge.reporting.exception;

/** A request parameter that is syntactically valid but not accepted (e.g. unknown export format). Maps to 400. */
public class InvalidRequestException extends RuntimeException {
    public InvalidRequestException(String message) {
        super(message);
    }
}
