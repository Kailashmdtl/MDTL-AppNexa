package com.mdtl.appforge.tenant.controller;

import com.mdtl.appforge.tenant.constants.ApiPaths;
import com.mdtl.appforge.tenant.dto.request.AddMemberRequest;
import com.mdtl.appforge.tenant.dto.request.ChangeRoleRequest;
import com.mdtl.appforge.tenant.dto.request.WorkspaceRequest;
import com.mdtl.appforge.tenant.dto.response.MemberResponse;
import com.mdtl.appforge.tenant.dto.response.PageResponse;
import com.mdtl.appforge.tenant.dto.response.WorkspaceResponse;
import com.mdtl.appforge.tenant.service.WorkspaceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping(ApiPaths.WORKSPACES)
@Tag(name = "Workspaces")
public class WorkspaceController {

    private static final Set<String> SORTABLE = Set.of("name", "slug", "createdAt", "updatedAt");

    private final WorkspaceService service;

    public WorkspaceController(WorkspaceService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List workspaces of the tenant (paged, search by name or slug)")
    public PageResponse<WorkspaceResponse> list(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "name") String sort,
            @RequestParam(defaultValue = "asc") String direction) {
        String sortField = SORTABLE.contains(sort) ? sort : "name";
        Sort.Direction dir = "desc".equalsIgnoreCase(direction) ? Sort.Direction.DESC : Sort.Direction.ASC;
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(dir, sortField).and(Sort.by(Sort.Direction.ASC, "id")));
        return service.search(tenantId, search, pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one workspace")
    public WorkspaceResponse get(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id) {
        return service.get(tenantId, id);
    }

    @PostMapping
    @Operation(summary = "Create a workspace (creator becomes its ADMIN member)")
    public ResponseEntity<WorkspaceResponse> create(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @Valid @RequestBody WorkspaceRequest request) {
        WorkspaceResponse created = service.create(tenantId, request);
        return ResponseEntity.created(URI.create(ApiPaths.WORKSPACES + "/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update workspace name, slug, description")
    public WorkspaceResponse update(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id, @Valid @RequestBody WorkspaceRequest request) {
        return service.update(tenantId, id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a workspace and its memberships")
    public void delete(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id) {
        service.delete(tenantId, id);
    }

    @GetMapping("/{id}/members")
    @Operation(summary = "List workspace members")
    public List<MemberResponse> members(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id) {
        return service.listMembers(tenantId, id);
    }

    @PostMapping("/{id}/members")
    @Operation(summary = "Add a member (ADMIN, DEVELOPER or VIEWER)")
    public ResponseEntity<MemberResponse> addMember(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id, @Valid @RequestBody AddMemberRequest request) {
        MemberResponse created = service.addMember(tenantId, id, request);
        return ResponseEntity.created(URI.create(ApiPaths.WORKSPACES + "/" + id + "/members/" + created.userId()))
                .body(created);
    }

    @PatchMapping("/{id}/members/{userId}")
    @Operation(summary = "Change a member's role")
    public MemberResponse changeRole(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id, @PathVariable String userId, @Valid @RequestBody ChangeRoleRequest request) {
        return service.changeRole(tenantId, id, userId, request.role());
    }

    @DeleteMapping("/{id}/members/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Remove a member (the last ADMIN cannot be removed)")
    public void removeMember(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id, @PathVariable String userId) {
        service.removeMember(tenantId, id, userId);
    }
}
