package com.mdtl.appforge.template.controller;

import com.mdtl.appforge.template.constants.ApiPaths;
import com.mdtl.appforge.template.constants.TemplateCategory;
import com.mdtl.appforge.template.dto.request.InstantiateTemplateRequest;
import com.mdtl.appforge.template.dto.request.TemplateRequest;
import com.mdtl.appforge.template.dto.response.InstantiatedTemplateResponse;
import com.mdtl.appforge.template.dto.response.PageResponse;
import com.mdtl.appforge.template.dto.response.TemplateResponse;
import com.mdtl.appforge.template.service.TemplateService;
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
@RequestMapping(ApiPaths.TEMPLATES)
@Tag(name = "Templates")
public class TemplateController {

    private static final Set<String> SORTABLE = Set.of("name", "category", "createdAt", "updatedAt");

    private final TemplateService service;

    public TemplateController(TemplateService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List templates (own + built-in; filter by category / builtIn, search name, description, tags)")
    public PageResponse<TemplateResponse> list(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @RequestParam(required = false) TemplateCategory category,
            @RequestParam(required = false) Boolean builtIn,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "name") String sort,
            @RequestParam(defaultValue = "asc") String direction) {
        String sortField = SORTABLE.contains(sort) ? sort : "name";
        Sort.Direction dir = "desc".equalsIgnoreCase(direction) ? Sort.Direction.DESC : Sort.Direction.ASC;
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(dir, sortField).and(Sort.by(Sort.Direction.ASC, "id")));
        return service.search(tenantId, category, builtIn, search, pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one template")
    public TemplateResponse get(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id) {
        return service.get(tenantId, id);
    }

    @PostMapping
    @Operation(summary = "Create a tenant template")
    public ResponseEntity<TemplateResponse> create(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @Valid @RequestBody TemplateRequest request) {
        TemplateResponse created = service.create(tenantId, request);
        return ResponseEntity.created(URI.create(ApiPaths.TEMPLATES + "/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a tenant template (built-in templates are read-only)")
    public TemplateResponse update(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id, @Valid @RequestBody TemplateRequest request) {
        return service.update(tenantId, id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a tenant template")
    public void delete(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id) {
        service.delete(tenantId, id);
    }

    @PostMapping("/{id}/instantiate")
    @Operation(summary = "Return the template content with {{placeholders}} replaced")
    public InstantiatedTemplateResponse instantiate(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id, @RequestBody(required = false) InstantiateTemplateRequest request) {
        return service.instantiate(tenantId, id, request == null ? null : request.values());
    }
}
