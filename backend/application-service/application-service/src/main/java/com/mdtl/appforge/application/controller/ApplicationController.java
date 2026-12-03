package com.mdtl.appforge.application.controller;

import com.mdtl.appforge.application.constants.ApiPaths;
import com.mdtl.appforge.application.constants.ApplicationStatus;
import com.mdtl.appforge.application.dto.request.ChangeStatusRequest;
import com.mdtl.appforge.application.dto.request.CreateApplicationRequest;
import com.mdtl.appforge.application.dto.request.RequirementsRequest;
import com.mdtl.appforge.application.dto.request.UpdateApplicationRequest;
import com.mdtl.appforge.application.dto.response.ApplicationResponse;
import com.mdtl.appforge.application.dto.response.PageResponse;
import com.mdtl.appforge.application.service.ApplicationService;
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
@RequestMapping(ApiPaths.APPLICATIONS)
@Tag(name = "Applications")
public class ApplicationController {

    private static final Set<String> SORTABLE = Set.of("name", "slug", "status", "createdAt", "updatedAt");

    private final ApplicationService service;

    public ApplicationController(ApplicationService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List applications (paged, filter by status and folder, search by name or slug)")
    public PageResponse<ApplicationResponse> list(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @RequestParam(required = false) ApplicationStatus status,
            @RequestParam(required = false) String folder,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "updatedAt") String sort,
            @RequestParam(defaultValue = "desc") String direction) {
        String sortField = SORTABLE.contains(sort) ? sort : "updatedAt";
        Sort.Direction dir = "asc".equalsIgnoreCase(direction) ? Sort.Direction.ASC : Sort.Direction.DESC;
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(dir, sortField).and(Sort.by(Sort.Direction.DESC, "id")));
        return service.search(tenantId, status, folder, search, pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one application")
    public ApplicationResponse get(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id) {
        return service.get(tenantId, id);
    }

    @PostMapping
    @Operation(summary = "Create an application (status DRAFT)")
    public ResponseEntity<ApplicationResponse> create(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @Valid @RequestBody CreateApplicationRequest request) {
        ApplicationResponse created = service.create(tenantId, request);
        return ResponseEntity.created(URI.create(ApiPaths.APPLICATIONS + "/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update application details")
    public ApplicationResponse update(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id, @Valid @RequestBody UpdateApplicationRequest request) {
        return service.update(tenantId, id, request);
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Change status (DRAFT, PUBLISHED, ARCHIVED)")
    public ApplicationResponse changeStatus(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id, @Valid @RequestBody ChangeStatusRequest request) {
        return service.changeStatus(tenantId, id, request.status());
    }

    @PostMapping("/{id}/publish")
    @Operation(summary = "Publish the application (re-publishing increments the version)")
    public ApplicationResponse publish(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id) {
        return service.publish(tenantId, id);
    }

    @PostMapping("/{id}/duplicate")
    @Operation(summary = "Duplicate an application as a new DRAFT named '<name> Copy'")
    public ResponseEntity<ApplicationResponse> duplicate(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id) {
        ApplicationResponse created = service.duplicate(tenantId, id);
        return ResponseEntity.created(URI.create(ApiPaths.APPLICATIONS + "/" + created.id())).body(created);
    }

    @PatchMapping("/{id}/requirements")
    @Operation(summary = "Replace the free-text requirements of an application")
    public ApplicationResponse updateRequirements(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id, @RequestBody RequirementsRequest request) {
        return service.updateRequirements(tenantId, id, request.requirements());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a DRAFT or ARCHIVED application")
    public void delete(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id) {
        service.delete(tenantId, id);
    }
}
