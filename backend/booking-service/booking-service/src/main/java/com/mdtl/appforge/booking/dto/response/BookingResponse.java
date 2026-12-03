package com.mdtl.appforge.booking.dto.response;

import com.mdtl.appforge.booking.constants.BookingStatus;

import java.time.Instant;

public record BookingResponse(Long id, Long applicationId, String reference, Long serviceId, String serviceName, String serviceSlug,
                              Long staffId, String staffName, BookingStatus status, Instant start, Instant end,
                              Customer customer, String notes, Long memberId, Instant reminderSentAt,
                              Instant cancelledAt, Instant createdAt, Instant updatedAt) {

    public record Customer(String name, String email, String phone) {
    }
}
