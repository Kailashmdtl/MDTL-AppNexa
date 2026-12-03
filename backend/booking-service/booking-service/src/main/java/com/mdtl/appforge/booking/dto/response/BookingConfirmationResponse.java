package com.mdtl.appforge.booking.dto.response;

import com.mdtl.appforge.booking.constants.BookingStatus;

import java.time.Instant;

/** Returned by public create / cancel. */
public record BookingConfirmationResponse(Long bookingId, String reference, BookingStatus status, Instant start,
                                          Instant end) {
}
