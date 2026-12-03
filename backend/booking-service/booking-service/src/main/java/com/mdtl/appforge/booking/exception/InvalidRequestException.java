package com.mdtl.appforge.booking.exception;

/** A malformed value that bean validation cannot catch (bad timezone, date range too long, ...) (400). */
public class InvalidRequestException extends RuntimeException {
    public InvalidRequestException(String message) {
        super(message);
    }
}
