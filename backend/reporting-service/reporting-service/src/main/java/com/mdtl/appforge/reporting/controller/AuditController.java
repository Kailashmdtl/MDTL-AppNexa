package com.mdtl.appforge.reporting.controller;

import com.mdtl.appforge.reporting.constants.ApiPaths;
import com.mdtl.appforge.reporting.dto.request.AuditEventRequest;
import com.mdtl.appforge.reporting.dto.response.AuditLogResponse;
import com.mdtl.appforge.reporting.dto.response.PageResponse;
import com.mdtl.appforge.reporting.service.AuditService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

@RestController
@RequestMapping(ApiPaths.AUDIT)
@Tag(name = "Audit log")
public class AuditController {

    private final AuditService service;

    public AuditController(AuditService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Record an audit event (service-to-service)")
    public AuditLogResponse record(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @Valid @RequestBody AuditEventRequest request) {
        return service.record(tenantId, request);
    }

    @GetMapping
    @Operation(summary = "Search the audit log (newest first); from/to are ISO-8601 instants, to is exclusive")
    public PageResponse<AuditLogResponse> search(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @RequestParam(required = false) String actor,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) String entityId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 200),
                Sort.by(Sort.Direction.DESC, "occurredAt").and(Sort.by(Sort.Direction.DESC, "id")));
        return service.search(tenantId, actor, action, entityType, entityId, from, to, pageable);
    }
}
