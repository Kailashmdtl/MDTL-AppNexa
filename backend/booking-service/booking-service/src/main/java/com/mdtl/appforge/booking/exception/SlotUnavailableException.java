package com.mdtl.appforge.booking.exception;

/** The requested slot is taken or not bookable (409). */
public class SlotUnavailableException extends RuntimeException {
    public SlotUnavailableException(String message) {
        super(message);
    }
}
