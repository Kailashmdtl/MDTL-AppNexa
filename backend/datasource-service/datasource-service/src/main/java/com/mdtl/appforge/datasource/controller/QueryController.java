package com.mdtl.appforge.datasource.controller;

import com.mdtl.appforge.datasource.constants.ApiPaths;
import com.mdtl.appforge.datasource.dto.request.ExecuteQueryRequest;
import com.mdtl.appforge.datasource.dto.request.QueryRequest;
import com.mdtl.appforge.datasource.dto.response.PageResponse;
import com.mdtl.appforge.datasource.dto.response.QueryResponse;
import com.mdtl.appforge.datasource.dto.response.QueryResultResponse;
import com.mdtl.appforge.datasource.service.QueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

@RestController
@RequestMapping(ApiPaths.QUERIES)
@Tag(name = "Queries")
public class QueryController {

    private final QueryService service;

    public QueryController(QueryService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List queries (paged, filter by applicationId and/or datasourceId)")
    public PageResponse<QueryResponse> list(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @RequestParam(required = false) Long applicationId,
            @RequestParam(required = false) Long datasourceId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 200),
                Sort.by("name").and(Sort.by("id")));
        return service.search(tenantId, applicationId, datasourceId, pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one query")
    public QueryResponse get(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id) {
        return service.get(tenantId, id);
    }

    @PostMapping
    @Operation(summary = "Create a query (SQL with {{param}} placeholders, or REST config)")
    public ResponseEntity<QueryResponse> create(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @Valid @RequestBody QueryRequest request) {
        QueryResponse created = service.create(tenantId, request);
        return ResponseEntity.created(URI.create(ApiPaths.QUERIES + "/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a query")
    public QueryResponse update(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id, @Valid @RequestBody QueryRequest request) {
        return service.update(tenantId, id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a query")
    public void delete(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id) {
        service.delete(tenantId, id);
    }

    @PostMapping("/{id}/execute")
    @Operation(summary = "Execute the query with parameter values; returns columns, rows, rowCount, durationMs")
    public QueryResultResponse execute(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id, @Valid @RequestBody(required = false) ExecuteQueryRequest request) {
        return service.execute(tenantId, id, request);
    }
}
