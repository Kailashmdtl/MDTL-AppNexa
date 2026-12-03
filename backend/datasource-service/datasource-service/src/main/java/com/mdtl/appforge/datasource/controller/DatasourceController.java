package com.mdtl.appforge.datasource.controller;

import com.mdtl.appforge.datasource.constants.ApiPaths;
import com.mdtl.appforge.datasource.constants.DatasourceType;
import com.mdtl.appforge.datasource.dto.request.DatasourceRequest;
import com.mdtl.appforge.datasource.dto.response.ConnectionTestResponse;
import com.mdtl.appforge.datasource.dto.response.DatasourceResponse;
import com.mdtl.appforge.datasource.dto.response.PageResponse;
import com.mdtl.appforge.datasource.dto.response.SchemaResponse;
import com.mdtl.appforge.datasource.service.DatasourceService;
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
@RequestMapping(ApiPaths.DATASOURCES)
@Tag(name = "Datasources")
public class DatasourceController {

    private static final Set<String> SORTABLE = Set.of("name", "type", "createdAt", "updatedAt");

    private final DatasourceService service;

    public DatasourceController(DatasourceService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List datasources (paged, filter by type, search by name)")
    public PageResponse<DatasourceResponse> list(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @RequestParam(required = false) DatasourceType type,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "name") String sort,
            @RequestParam(defaultValue = "asc") String direction) {
        String sortField = SORTABLE.contains(sort) ? sort : "name";
        Sort.Direction dir = "desc".equalsIgnoreCase(direction) ? Sort.Direction.DESC : Sort.Direction.ASC;
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(dir, sortField).and(Sort.by(Sort.Direction.DESC, "id")));
        return service.search(tenantId, type, search, pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one datasource (secret masked)")
    public DatasourceResponse get(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id) {
        return service.get(tenantId, id);
    }

    @PostMapping
    @Operation(summary = "Create a datasource (secret is encrypted at rest)")
    public ResponseEntity<DatasourceResponse> create(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @Valid @RequestBody DatasourceRequest request) {
        DatasourceResponse created = service.create(tenantId, request);
        return ResponseEntity.created(URI.create(ApiPaths.DATASOURCES + "/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a datasource (secret null or ****** keeps the stored one, empty clears it)")
    public DatasourceResponse update(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id, @Valid @RequestBody DatasourceRequest request) {
        return service.update(tenantId, id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a datasource that no query uses")
    public void delete(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id) {
        service.delete(tenantId, id);
    }

    @PostMapping("/{id}/test")
    @Operation(summary = "Test the connection (JDBC login or HTTP GET on the base URL)")
    public ConnectionTestResponse test(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id) {
        return service.testConnection(tenantId, id);
    }

    @GetMapping("/{id}/schema")
    @Operation(summary = "Browse tables and columns of a SQL datasource")
    public SchemaResponse schema(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id) {
        return service.schema(tenantId, id);
    }
}
