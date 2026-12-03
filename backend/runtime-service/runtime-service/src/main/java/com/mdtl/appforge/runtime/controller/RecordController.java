package com.mdtl.appforge.runtime.controller;

import com.mdtl.appforge.runtime.constants.ApiPaths;
import com.mdtl.appforge.runtime.constants.RuleTrigger;
import com.mdtl.appforge.runtime.dto.request.RecordRequest;
import com.mdtl.appforge.runtime.dto.response.PageResponse;
import com.mdtl.appforge.runtime.dto.response.RecordResponse;
import com.mdtl.appforge.runtime.service.RecordService;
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
@RequestMapping(ApiPaths.RUNTIME_APPS + "/{applicationId}/collections/{key}/records")
@Tag(name = "Records")
public class RecordController {

    private static final Set<String> SORTABLE = Set.of("id", "createdAt", "updatedAt");

    private final RecordService service;

    public RecordController(RecordService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List records (paged; optional filter field=value on a top-level JSON field)")
    public PageResponse<RecordResponse> list(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long applicationId, @PathVariable String key,
            @RequestParam(required = false) String field,
            @RequestParam(required = false) String value,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sort,
            @RequestParam(defaultValue = "desc") String direction) {
        String sortField = SORTABLE.contains(sort) ? sort : "createdAt";
        Sort.Direction dir = "asc".equalsIgnoreCase(direction) ? Sort.Direction.ASC : Sort.Direction.DESC;
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(dir, sortField).and(Sort.by(Sort.Direction.DESC, "id")));
        return service.search(tenantId, applicationId, key, field, value, pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one record")
    public RecordResponse get(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long applicationId, @PathVariable String key, @PathVariable Long id) {
        return service.get(tenantId, applicationId, key, id);
    }

    @PostMapping
    @Operation(summary = "Create a record; rules run with trigger ON_CREATE (default) or ON_SUBMIT")
    public ResponseEntity<RecordResponse> create(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long applicationId, @PathVariable String key,
            @RequestParam(defaultValue = "ON_CREATE") RuleTrigger trigger,
            @Valid @RequestBody RecordRequest request) {
        RecordResponse created = service.create(tenantId, applicationId, key, request, trigger);
        return ResponseEntity.created(URI.create(ApiPaths.RUNTIME_APPS + "/" + applicationId + "/collections/"
                + key + "/records/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Replace a record's data; rules run with trigger ON_UPDATE")
    public RecordResponse update(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long applicationId, @PathVariable String key, @PathVariable Long id,
            @Valid @RequestBody RecordRequest request) {
        return service.update(tenantId, applicationId, key, id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a record")
    public void delete(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long applicationId, @PathVariable String key, @PathVariable Long id) {
        service.delete(tenantId, applicationId, key, id);
    }
}
