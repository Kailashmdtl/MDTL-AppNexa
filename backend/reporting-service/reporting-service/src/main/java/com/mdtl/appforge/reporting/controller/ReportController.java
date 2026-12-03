package com.mdtl.appforge.reporting.controller;

import com.mdtl.appforge.reporting.constants.ApiPaths;
import com.mdtl.appforge.reporting.constants.ExportFormat;
import com.mdtl.appforge.reporting.dto.request.ReportRequest;
import com.mdtl.appforge.reporting.dto.request.RunReportRequest;
import com.mdtl.appforge.reporting.dto.response.PageResponse;
import com.mdtl.appforge.reporting.dto.response.ReportResponse;
import com.mdtl.appforge.reporting.dto.response.ReportRunResponse;
import com.mdtl.appforge.reporting.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping(ApiPaths.REPORTS)
@Tag(name = "Reports")
public class ReportController {

    private static final Set<String> SORTABLE = Set.of("name", "createdAt", "updatedAt");

    private final ReportService service;

    public ReportController(ReportService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List reports (paged, filter by application, search by name)")
    public PageResponse<ReportResponse> list(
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
    @Operation(summary = "Get one report definition")
    public ReportResponse get(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id) {
        return service.get(tenantId, id);
    }

    @PostMapping
    @Operation(summary = "Create a report")
    public ResponseEntity<ReportResponse> create(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @Valid @RequestBody ReportRequest request) {
        ReportResponse created = service.create(tenantId, request);
        return ResponseEntity.created(URI.create(ApiPaths.REPORTS + "/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Replace a report definition")
    public ReportResponse update(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id, @Valid @RequestBody ReportRequest request) {
        return service.update(tenantId, id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a report")
    public void delete(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id) {
        service.delete(tenantId, id);
    }

    @PostMapping("/{id}/run")
    @Operation(summary = "Run the report: executes its query, then filters, sorts, groups, aggregates and formats")
    public ReportRunResponse run(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id, @RequestBody(required = false) RunReportRequest request) {
        return service.run(tenantId, id, request == null ? null : request.params());
    }

    @GetMapping("/{id}/export")
    @Operation(summary = "Export with default params (format=csv|xlsx|pdf)")
    public ResponseEntity<byte[]> exportGet(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id, @RequestParam(defaultValue = "csv") String format) {
        return file(service.export(tenantId, id, null, ExportFormat.from(format)));
    }

    @PostMapping("/{id}/export")
    @Operation(summary = "Export with runtime params (format=csv|xlsx|pdf)")
    public ResponseEntity<byte[]> exportPost(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id, @RequestParam(defaultValue = "csv") String format,
            @RequestBody(required = false) RunReportRequest request) {
        return file(service.export(tenantId, id, request == null ? null : request.params(),
                ExportFormat.from(format)));
    }

    private static ResponseEntity<byte[]> file(ReportService.ExportFile f) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(f.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(f.filename(), StandardCharsets.UTF_8).build().toString())
                .contentLength(f.content().length)
                .body(f.content());
    }
}
