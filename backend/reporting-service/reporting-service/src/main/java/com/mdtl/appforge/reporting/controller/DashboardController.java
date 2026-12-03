package com.mdtl.appforge.reporting.controller;

import com.mdtl.appforge.reporting.constants.ApiPaths;
import com.mdtl.appforge.reporting.dto.request.DashboardDataRequest;
import com.mdtl.appforge.reporting.dto.request.DashboardRequest;
import com.mdtl.appforge.reporting.dto.response.DashboardDataResponse;
import com.mdtl.appforge.reporting.dto.response.DashboardResponse;
import com.mdtl.appforge.reporting.dto.response.PageResponse;
import com.mdtl.appforge.reporting.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.Set;

@RestController
@RequestMapping(ApiPaths.DASHBOARDS)
@Tag(name = "Dashboards")
public class DashboardController {

    private static final Set<String> SORTABLE = Set.of("name", "createdAt", "updatedAt");

    private final DashboardService service;

    public DashboardController(DashboardService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List dashboards (paged, filter by application, search by name)")
    public PageResponse<DashboardResponse> list(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @RequestParam(required = false) Long applicationId,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "updatedAt") String sort,
            @RequestParam(defaultValue = "desc") String direction) {
        String sortField = SORTABLE.contains(sort) ? sort : "updatedAt";
        Sort.Direction dir = "asc".equalsIgnoreCase(direction) ? Sort.Direction.ASC : Sort.Direction.DESC;
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(dir, sortField).and(Sort.by(Sort.Direction.DESC, "id")));
        return service.search(tenantId, applicationId, search, pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one dashboard with its layout")
    public DashboardResponse get(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id) {
        return service.get(tenantId, id);
    }

    @PostMapping
    @Operation(summary = "Create a dashboard")
    public ResponseEntity<DashboardResponse> create(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @Valid @RequestBody DashboardRequest request) {
        DashboardResponse created = service.create(tenantId, request);
        return ResponseEntity.created(URI.create(ApiPaths.DASHBOARDS + "/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Replace a dashboard (name, layout, widgets)")
    public DashboardResponse update(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id, @Valid @RequestBody DashboardRequest request) {
        return service.update(tenantId, id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a dashboard")
    public void delete(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id) {
        service.delete(tenantId, id);
    }

    @PostMapping("/{id}/data")
    @Operation(summary = "Compute data for every widget (KPI value, chart labels + series, table rows)")
    public DashboardDataResponse data(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id, @RequestBody(required = false) DashboardDataRequest request) {
        return service.data(tenantId, id, request == null ? null : request.params());
    }
}
