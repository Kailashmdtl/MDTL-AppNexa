package com.mdtl.appforge.booking.service;

import com.mdtl.appforge.booking.constants.BookingStatus;
import com.mdtl.appforge.booking.dto.request.CreateBookingRequest;
import com.mdtl.appforge.booking.dto.response.BookingConfirmationResponse;
import com.mdtl.appforge.booking.dto.response.BookingResponse;
import com.mdtl.appforge.booking.dto.response.PageResponse;

import java.time.Instant;

public interface BookingService {

    /** Public: books a slot (re-checked under a staff row lock); 409 when taken. memberToken may be null. */
    BookingConfirmationResponse create(Long appId, CreateBookingRequest request, String memberToken);

    /** Public: cancels by reference + email, only inside the cancellation window. */
    BookingConfirmationResponse cancel(Long appId, String reference, String email);

    /** Public, member token required. */
    PageResponse<BookingResponse> myBookings(Long appId, String memberToken, int page, int size);

    PageResponse<BookingResponse> list(String tenantId, Long appId, Instant from, Instant to, Long staffId,
                                       Long serviceId, BookingStatus status, int page, int size);

    BookingResponse get(String tenantId, Long appId, Long id);

    BookingResponse changeStatus(String tenantId, Long appId, Long id, BookingStatus status);

    BookingResponse reschedule(String tenantId, Long appId, Long id, Instant start);
}
