package com.mdtl.appforge.booking.dto.request;

import com.mdtl.appforge.booking.constants.BookingStatus;
import jakarta.validation.constraints.NotNull;

public record BookingStatusRequest(@NotNull BookingStatus status) {
}
