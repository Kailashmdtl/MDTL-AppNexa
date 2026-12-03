package com.mdtl.appforge.workflow.security;

import com.mdtl.appforge.workflow.constants.ApiPaths;

import java.util.Set;

/** The acting user: id plus role names (without ROLE_ prefix). */
public record Caller(String userId, Set<String> roles) {

    public Caller {
        roles = roles == null ? Set.of() : Set.copyOf(roles);
    }

    public boolean isAdmin() {
        return roles.contains(ApiPaths.ADMIN_ROLE);
    }

    public boolean hasRole(String role) {
        return role != null && roles.contains(role);
    }
}
