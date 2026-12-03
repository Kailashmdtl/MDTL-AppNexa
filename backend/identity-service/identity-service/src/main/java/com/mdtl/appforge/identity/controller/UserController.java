package com.mdtl.appforge.identity.controller;

import com.mdtl.appforge.identity.constants.ApiPaths;
import com.mdtl.appforge.identity.dto.request.*;
import com.mdtl.appforge.identity.dto.response.PageResponse;
import com.mdtl.appforge.identity.dto.response.RoleResponse;
import com.mdtl.appforge.identity.dto.response.UserResponse;
import com.mdtl.appforge.identity.service.UserService;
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
@Tag(name = "Users")
public class UserController {

    private static final Set<String> SORTABLE = Set.of("username", "email", "displayName", "createdAt",
            "updatedAt", "lastLoginAt");

    private final UserService service;

    public UserController(UserService service) {
        this.service = service;
    }

    @GetMapping(ApiPaths.USERS)
    @Operation(summary = "List users (paged, filter by enabled, search username/email/display name)")
    public PageResponse<UserResponse> list(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @RequestParam(required = false) Boolean enabled,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "username") String sort,
            @RequestParam(defaultValue = "asc") String direction) {
        String sortField = SORTABLE.contains(sort) ? sort : "username";
        Sort.Direction dir = "desc".equalsIgnoreCase(direction) ? Sort.Direction.DESC : Sort.Direction.ASC;
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(dir, sortField).and(Sort.by(Sort.Direction.ASC, "id")));
        return service.search(tenantId, enabled, search, pageable);
    }

    @GetMapping(ApiPaths.USERS + "/{id}")
    @Operation(summary = "Get one user (404 when missing)")
    public UserResponse get(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id) {
        return service.get(tenantId, id);
    }

    @PostMapping(ApiPaths.USERS)
    @Operation(summary = "Create a user with a password (ADMIN); roles default to VIEWER")
    public ResponseEntity<UserResponse> create(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @Valid @RequestBody CreateUserRequest request) {
        UserResponse created = service.create(tenantId, request);
        return ResponseEntity.created(URI.create(ApiPaths.USERS + "/" + created.id())).body(created);
    }

    @PutMapping(ApiPaths.USERS + "/{id}")
    @Operation(summary = "Update email / display name (ADMIN)")
    public UserResponse update(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id, @Valid @RequestBody UpdateUserRequest request) {
        return service.update(tenantId, id, request);
    }

    @PatchMapping(ApiPaths.USERS + "/{id}/enabled")
    @Operation(summary = "Enable or disable a user (ADMIN)")
    public UserResponse setEnabled(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id, @Valid @RequestBody ChangeEnabledRequest request) {
        return service.setEnabled(tenantId, id, request.enabled());
    }

    @PutMapping(ApiPaths.USERS + "/{id}/roles")
    @Operation(summary = "Replace the user's roles (ADMIN)")
    public UserResponse assignRoles(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id, @Valid @RequestBody AssignRolesRequest request) {
        return service.assignRoles(tenantId, id, request.roles());
    }

    @PutMapping(ApiPaths.USERS + "/{id}/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Set a new password for the user (ADMIN)")
    public void resetPassword(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id, @Valid @RequestBody ResetPasswordRequest request) {
        service.resetPassword(tenantId, id, request.newPassword());
    }

    @GetMapping(ApiPaths.ROLES)
    @Operation(summary = "List built-in roles")
    public List<RoleResponse> roles() {
        return service.roles();
    }
}
