package com.mdtl.appforge.booking.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** A weekly-hours window, "HH:mm" (24h) in the staff timezone. Used in requests and responses. */
public record TimeRangeDto(
        @NotBlank @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "HH:mm") String from,
        @NotBlank @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "HH:mm") String to) {
}
