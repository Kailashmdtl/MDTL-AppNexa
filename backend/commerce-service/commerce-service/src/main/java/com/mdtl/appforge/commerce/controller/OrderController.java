package com.mdtl.appforge.commerce.controller;

import com.mdtl.appforge.commerce.constants.ApiPaths;
import com.mdtl.appforge.commerce.dto.request.OrderStatusRequest;
import com.mdtl.appforge.commerce.dto.response.OrderResponse;
import com.mdtl.appforge.commerce.dto.response.PageResponse;
import com.mdtl.appforge.commerce.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping(ApiPaths.ADMIN_APPS + "/{appId}/orders")
@Tag(name = "Orders (admin)")
public class OrderController {

    private final OrderService service;

    public OrderController(OrderService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List orders, newest first; filter by status, search (number/email/name), from/to (yyyy-MM-dd, UTC)")
    public PageResponse<OrderResponse> list(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId, @RequestParam(required = false) String status,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return service.list(tenantId, appId, status, search, from, to, page, size);
    }

    @GetMapping("/{id}")
    public OrderResponse get(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId, @PathVariable Long id) {
        return service.get(tenantId, appId, id);
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "PENDING->PAID->FULFILLED->DELIVERED; CANCELLED/REFUNDED from PENDING or PAID; else 422")
    public OrderResponse changeStatus(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long appId, @PathVariable Long id, @Valid @RequestBody OrderStatusRequest request) {
        return service.changeStatus(tenantId, appId, id, request);
    }
}
