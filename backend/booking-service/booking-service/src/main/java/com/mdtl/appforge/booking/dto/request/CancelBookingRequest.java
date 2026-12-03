package com.mdtl.appforge.booking.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/** The customer proves ownership of the reference with the email used to book. */
public record CancelBookingRequest(@NotBlank @Email String email) {
}
