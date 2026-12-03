package com.mdtl.appforge.designer.controller;

import com.mdtl.appforge.designer.constants.ApiPaths;
import com.mdtl.appforge.designer.dto.request.CreatePageRequest;
import com.mdtl.appforge.designer.dto.request.UpdatePageRequest;
import com.mdtl.appforge.designer.dto.response.DesignPageResponse;
import com.mdtl.appforge.designer.dto.response.PageExportResponse;
import com.mdtl.appforge.designer.dto.response.PageResponse;
import com.mdtl.appforge.designer.dto.response.PageVersionResponse;
import com.mdtl.appforge.designer.service.PageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping(ApiPaths.PAGES)
@Tag(name = "Pages")
public class PageController {

    private final PageService service;

    public PageController(PageService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List the pages of an application, ordered by sortOrder")
    public List<DesignPageResponse> list(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @RequestParam Long applicationId) {
        return service.listByApplication(tenantId, applicationId);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one page with its layout")
    public DesignPageResponse get(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id) {
        return service.get(tenantId, id);
    }

    @PostMapping
    @Operation(summary = "Create a page (version 1)")
    public ResponseEntity<DesignPageResponse> create(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @Valid @RequestBody CreatePageRequest request) {
        DesignPageResponse created = service.create(tenantId, request);
        return ResponseEntity.created(URI.create(ApiPaths.PAGES + "/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Save a page (creates a new version)")
    public DesignPageResponse update(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id, @Valid @RequestBody UpdatePageRequest request) {
        return service.update(tenantId, id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a page and its versions")
    public void delete(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id) {
        service.delete(tenantId, id);
    }

    @GetMapping("/{id}/versions")
    @Operation(summary = "List page versions, newest first (without JSON bodies)")
    public PageResponse<PageVersionResponse> versions(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.versions(tenantId, id, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100)));
    }

    @GetMapping("/{id}/versions/{version}")
    @Operation(summary = "Get one version with its layout, styles and settings")
    public PageVersionResponse version(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id, @PathVariable int version) {
        return service.version(tenantId, id, version);
    }

    @PostMapping("/{id}/versions/{version}/restore")
    @Operation(summary = "Restore a version (saved as a new version)")
    public DesignPageResponse restore(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id, @PathVariable int version) {
        return service.restore(tenantId, id, version);
    }

    @GetMapping("/{id}/export")
    @Operation(summary = "Export the page as static HTML and CSS")
    public PageExportResponse export(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id) {
        return service.export(tenantId, id);
    }
}
