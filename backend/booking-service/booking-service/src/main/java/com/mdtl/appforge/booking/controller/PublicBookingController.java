package com.mdtl.appforge.booking.controller;

import com.mdtl.appforge.booking.constants.ApiPaths;
import com.mdtl.appforge.booking.dto.request.CancelBookingRequest;
import com.mdtl.appforge.booking.dto.request.CreateBookingRequest;
import com.mdtl.appforge.booking.dto.response.BookingConfirmationResponse;
import com.mdtl.appforge.booking.dto.response.BookingResponse;
import com.mdtl.appforge.booking.dto.response.PageResponse;
import com.mdtl.appforge.booking.dto.response.PublicServiceResponse;
import com.mdtl.appforge.booking.dto.response.SlotResponse;
import com.mdtl.appforge.booking.security.MemberTokenService;
import com.mdtl.appforge.booking.service.BookingService;
import com.mdtl.appforge.booking.service.PublicCatalogService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/** Public site API (permitAll). my/bookings needs a site member token (Authorization: Bearer ...). */
@RestController
@RequestMapping(ApiPaths.PUBLIC_APP)
@Tag(name = "Booking public")
public class PublicBookingController {

    private final PublicCatalogService catalog;
    private final BookingService bookings;

    public PublicBookingController(PublicCatalogService catalog, BookingService bookings) {
        this.catalog = catalog;
        this.bookings = bookings;
    }

    @GetMapping("/services")
    public List<PublicServiceResponse> services(@PathVariable Long appId) {
        return catalog.listServices(appId);
    }

    @GetMapping("/services/{slug}")
    public PublicServiceResponse service(@PathVariable Long appId, @PathVariable String slug) {
        return catalog.getService(appId, slug);
    }

    @GetMapping("/services/{slug}/availability")
    public List<SlotResponse> availability(
            @PathVariable Long appId, @PathVariable String slug,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Long staffId) {
        return catalog.availability(appId, slug, from, to, staffId);
    }

    /** A member token is optional; when present and valid the booking is linked to the member. */
    @PostMapping("/bookings")
    @ResponseStatus(HttpStatus.CREATED)
    public BookingConfirmationResponse book(
            @PathVariable Long appId, @Valid @RequestBody CreateBookingRequest request,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return bookings.create(appId, request, MemberTokenService.bearer(authorization));
    }

    @PostMapping("/bookings/{reference}/cancel")
    public BookingConfirmationResponse cancel(@PathVariable Long appId, @PathVariable String reference,
                                              @Valid @RequestBody CancelBookingRequest request) {
        return bookings.cancel(appId, reference, request.email());
    }

    @GetMapping("/my/bookings")
    public PageResponse<BookingResponse> myBookings(
            @PathVariable Long appId,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return bookings.myBookings(appId, MemberTokenService.bearer(authorization), page, size);
    }
}
