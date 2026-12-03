package com.mdtl.appforge.workflow.controller;

import com.mdtl.appforge.workflow.constants.ApiPaths;
import com.mdtl.appforge.workflow.dto.request.WorkflowDefinitionRequest;
import com.mdtl.appforge.workflow.dto.response.PageResponse;
import com.mdtl.appforge.workflow.dto.response.WorkflowDefinitionResponse;
import com.mdtl.appforge.workflow.service.WorkflowDefinitionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.Set;

@RestController
@RequestMapping(ApiPaths.WORKFLOWS)
@Tag(name = "Workflow definitions")
public class WorkflowDefinitionController {

    private static final Set<String> SORTABLE = Set.of("name", "version", "createdAt", "updatedAt");

    private final WorkflowDefinitionService service;

    public WorkflowDefinitionController(WorkflowDefinitionService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List workflow definitions (paged, filter by applicationId, active)")
    public PageResponse<WorkflowDefinitionResponse> list(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @RequestParam(required = false) Long applicationId,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "updatedAt") String sort,
            @RequestParam(defaultValue = "desc") String direction) {
        return service.search(tenantId, applicationId, active,
                Paging.of(page, size, sort, direction, SORTABLE, "updatedAt"));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one workflow definition")
    public WorkflowDefinitionResponse get(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id) {
        return service.get(tenantId, id);
    }

    @PostMapping
    @Operation(summary = "Create a workflow definition (version 1)")
    public ResponseEntity<WorkflowDefinitionResponse> create(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @Valid @RequestBody WorkflowDefinitionRequest request) {
        WorkflowDefinitionResponse created = service.create(tenantId, request);
        return ResponseEntity.created(URI.create(ApiPaths.WORKFLOWS + "/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a workflow definition (increments the version)")
    public WorkflowDefinitionResponse update(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id, @Valid @RequestBody WorkflowDefinitionRequest request) {
        return service.update(tenantId, id, request);
    }

    @PatchMapping("/{id}/active")
    @Operation(summary = "Activate or deactivate a workflow definition")
    public WorkflowDefinitionResponse setActive(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id, @RequestParam boolean active) {
        return service.setActive(tenantId, id, active);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a workflow definition that has no instances")
    public void delete(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id) {
        service.delete(tenantId, id);
    }
}
