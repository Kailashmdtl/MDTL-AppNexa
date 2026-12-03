package com.mdtl.appforge.runtime.controller;

import jakarta.validation.Valid;
import com.mdtl.appforge.runtime.dto.request.DeployRequest;
import com.mdtl.appforge.runtime.constants.ApiPaths;
import com.mdtl.appforge.runtime.dto.response.DeploymentResponse;
import com.mdtl.appforge.runtime.dto.response.PageResponse;
import com.mdtl.appforge.runtime.service.DeploymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

@RestController
@RequestMapping(ApiPaths.RUNTIME_APPS)
@Tag(name = "Deployments")
public class DeploymentController {

    private final DeploymentService service;

    public DeploymentController(DeploymentService service) {
        this.service = service;
    }

    @PostMapping("/{applicationId}/deployments")
    @Operation(summary = "Snapshot a PUBLISHED application (+ its pages) as a new active deployment; optional body {name, environment, notes}")
    public ResponseEntity<DeploymentResponse> deploy(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long applicationId,
            @Valid @RequestBody(required = false) DeployRequest request) {
        DeploymentResponse created = service.deploy(tenantId, applicationId, request);
        return ResponseEntity.created(URI.create(ApiPaths.RUNTIME_APPS + "/" + applicationId + "/deployments/"
                + created.id())).body(created);
    }

    @GetMapping("/{applicationId}/deployments")
    @Operation(summary = "List deployments of an application (newest first, without snapshot)")
    public PageResponse<DeploymentResponse> list(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long applicationId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.DESC, "version"));
        return service.list(tenantId, applicationId, pageable);
    }

    @GetMapping("/{applicationId}/deployments/{deploymentId}")
    @Operation(summary = "Get one deployment with its snapshot")
    public DeploymentResponse get(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long applicationId, @PathVariable Long deploymentId) {
        return service.get(tenantId, applicationId, deploymentId);
    }

    @PostMapping("/{applicationId}/deployments/{deploymentId}/rollback")
    @Operation(summary = "Make a previous deployment the active one")
    public DeploymentResponse rollback(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long applicationId, @PathVariable Long deploymentId) {
        return service.rollback(tenantId, applicationId, deploymentId);
    }

    @GetMapping("/by-slug/{slug}")
    @Operation(summary = "Active deployment of an app by slug (loaded by the runtime viewer)")
    public DeploymentResponse bySlug(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable String slug) {
        return service.getActiveBySlug(tenantId, slug);
    }
}
