package com.mdtl.appforge.tenant.controller;

import com.mdtl.appforge.tenant.constants.ApiPaths;
import com.mdtl.appforge.tenant.constants.TenantStatus;
import com.mdtl.appforge.tenant.dto.request.CreateTenantRequest;
import com.mdtl.appforge.tenant.dto.request.UpdateTenantRequest;
import com.mdtl.appforge.tenant.dto.response.PageResponse;
import com.mdtl.appforge.tenant.dto.response.TenantResponse;
import com.mdtl.appforge.tenant.service.TenantService;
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
@RequestMapping(ApiPaths.TENANTS)
@Tag(name = "Tenants")
public class TenantController {

    private static final Set<String> SORTABLE = Set.of("name", "code", "status", "createdAt", "updatedAt");

    private final TenantService service;

    public TenantController(TenantService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List tenants (paged, filter by status, search by name or code)")
    public PageResponse<TenantResponse> list(
            @RequestParam(required = false) TenantStatus status,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "name") String sort,
            @RequestParam(defaultValue = "asc") String direction) {
        String sortField = SORTABLE.contains(sort) ? sort : "name";
        Sort.Direction dir = "desc".equalsIgnoreCase(direction) ? Sort.Direction.DESC : Sort.Direction.ASC;
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(dir, sortField).and(Sort.by(Sort.Direction.ASC, "id")));
        return service.search(status, search, pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one tenant")
    public TenantResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @GetMapping("/code/{code}")
    @Operation(summary = "Get a tenant by its code (the X-Tenant-Id value)")
    public TenantResponse getByCode(@PathVariable String code) {
        return service.getByCode(code);
    }

    @PostMapping
    @Operation(summary = "Create a tenant (ADMIN; code generated from name if empty)")
    public ResponseEntity<TenantResponse> create(@Valid @RequestBody CreateTenantRequest request) {
        TenantResponse created = service.create(request);
        return ResponseEntity.created(URI.create(ApiPaths.TENANTS + "/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update tenant name, plan and settings (ADMIN)")
    public TenantResponse update(@PathVariable Long id, @Valid @RequestBody UpdateTenantRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/{id}/suspend")
    @Operation(summary = "Suspend a tenant (ADMIN)")
    public TenantResponse suspend(@PathVariable Long id) {
        return service.changeStatus(id, TenantStatus.SUSPENDED);
    }

    @PostMapping("/{id}/activate")
    @Operation(summary = "Re-activate a tenant (ADMIN)")
    public TenantResponse activate(@PathVariable Long id) {
        return service.changeStatus(id, TenantStatus.ACTIVE);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a tenant without workspaces (ADMIN; not the default tenant)")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
