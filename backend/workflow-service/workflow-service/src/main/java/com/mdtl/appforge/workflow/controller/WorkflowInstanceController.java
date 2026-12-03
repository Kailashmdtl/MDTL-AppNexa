package com.mdtl.appforge.workflow.controller;

import com.mdtl.appforge.workflow.constants.ApiPaths;
import com.mdtl.appforge.workflow.constants.WorkflowStatus;
import com.mdtl.appforge.workflow.dto.request.DecisionRequest;
import com.mdtl.appforge.workflow.dto.request.RejectRequest;
import com.mdtl.appforge.workflow.dto.request.StartWorkflowRequest;
import com.mdtl.appforge.workflow.dto.response.PageResponse;
import com.mdtl.appforge.workflow.dto.response.WorkflowInstanceResponse;
import com.mdtl.appforge.workflow.security.CurrentUser;
import com.mdtl.appforge.workflow.service.WorkflowInstanceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.Set;

/**
 * Workflow instances. The acting user comes from the JWT; when security is disabled ?userId=&roles=a,b is used.
 */
@RestController
@RequestMapping(ApiPaths.INSTANCES)
@Tag(name = "Workflow instances")
public class WorkflowInstanceController {

    private static final Set<String> SORTABLE = Set.of("startedAt", "updatedAt", "status", "completedAt");

    private final WorkflowInstanceService service;
    private final CurrentUser currentUser;

    public WorkflowInstanceController(WorkflowInstanceService service, CurrentUser currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @PostMapping
    @Operation(summary = "Start a workflow for a record")
    public ResponseEntity<WorkflowInstanceResponse> start(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @RequestParam(required = false) String userId,
            @RequestParam(required = false) String roles,
            @Valid @RequestBody StartWorkflowRequest request) {
        WorkflowInstanceResponse started = service.start(tenantId, request, currentUser.resolve(userId, roles));
        return ResponseEntity.created(URI.create(ApiPaths.INSTANCES + "/" + started.id())).body(started);
    }

    @GetMapping
    @Operation(summary = "List instances (paged, filter by status, definitionId, recordRef)")
    public PageResponse<WorkflowInstanceResponse> list(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @RequestParam(required = false) WorkflowStatus status,
            @RequestParam(required = false) Long definitionId,
            @RequestParam(required = false) String recordRef,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "startedAt") String sort,
            @RequestParam(defaultValue = "desc") String direction) {
        return service.search(tenantId, status, definitionId, recordRef,
                Paging.of(page, size, sort, direction, SORTABLE, "startedAt"));
    }

    @GetMapping("/tasks/my")
    @Operation(summary = "My pending approval tasks (by user id or role)")
    public PageResponse<WorkflowInstanceResponse> myTasks(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @RequestParam(required = false) String userId,
            @RequestParam(required = false) String roles,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.pendingTasks(tenantId, currentUser.resolve(userId, roles),
                Paging.of(page, size, "startedAt", "asc", SORTABLE, "startedAt"));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one instance with its history")
    public WorkflowInstanceResponse get(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id) {
        return service.get(tenantId, id);
    }

    @PostMapping("/{id}/approve")
    @Operation(summary = "Approve the current step")
    public WorkflowInstanceResponse approve(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id,
            @RequestParam(required = false) String userId,
            @RequestParam(required = false) String roles,
            @Valid @RequestBody(required = false) DecisionRequest request) {
        return service.approve(tenantId, id, request == null ? null : request.comment(),
                currentUser.resolve(userId, roles));
    }

    @PostMapping("/{id}/reject")
    @Operation(summary = "Reject the current step (comment required)")
    public WorkflowInstanceResponse reject(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id,
            @RequestParam(required = false) String userId,
            @RequestParam(required = false) String roles,
            @Valid @RequestBody RejectRequest request) {
        return service.reject(tenantId, id, request.comment(), currentUser.resolve(userId, roles));
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Cancel a running instance (starter or ADMIN)")
    public WorkflowInstanceResponse cancel(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id,
            @RequestParam(required = false) String userId,
            @RequestParam(required = false) String roles,
            @Valid @RequestBody(required = false) DecisionRequest request) {
        return service.cancel(tenantId, id, request == null ? null : request.comment(),
                currentUser.resolve(userId, roles));
    }
}
