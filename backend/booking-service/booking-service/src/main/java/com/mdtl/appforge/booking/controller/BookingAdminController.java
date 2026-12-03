package com.mdtl.appforge.booking.controller;

import com.mdtl.appforge.booking.constants.ApiPaths;
import com.mdtl.appforge.booking.constants.BookingStatus;
import com.mdtl.appforge.booking.dto.request.BookingStatusRequest;
import com.mdtl.appforge.booking.dto.request.RescheduleRequest;
import com.mdtl.appforge.booking.dto.response.BookingResponse;
import com.mdtl.appforge.booking.dto.response.PageResponse;
import com.mdtl.appforge.booking.service.BookingService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

/** Admin: bookings of one application. */
@RestController
@RequestMapping(ApiPaths.ADMIN + "/bookings")
@Tag(name = "Booking admin: bookings")
public class BookingAdminController {

    private final BookingService service;

    public BookingAdminController(BookingService service) {
        this.service = service;
    }

    /** from/to are instants (ISO-8601) and filter on start: from &lt;= start &lt; to. Sorted by start ascending. */
    @GetMapping
    public PageResponse<BookingResponse> list(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(required = false) Long staffId,
            @RequestParam(required = false) Long serviceId,
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.list(tenantId, appId, from, to, staffId, serviceId, status, page, size);
    }

    @GetMapping("/{id}")
    public BookingResponse get(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId, @PathVariable Long id) {
        return service.get(tenantId, appId, id);
    }

    @PatchMapping("/{id}/status")
    public BookingResponse changeStatus(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId, @PathVariable Long id, @Valid @RequestBody BookingStatusRequest request) {
        return service.changeStatus(tenantId, appId, id, request.status());
    }

    @PutMapping("/{id}/reschedule")
    public BookingResponse reschedule(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId, @PathVariable Long id, @Valid @RequestBody RescheduleRequest request) {
        return service.reschedule(tenantId, appId, id, request.start());
    }
}
