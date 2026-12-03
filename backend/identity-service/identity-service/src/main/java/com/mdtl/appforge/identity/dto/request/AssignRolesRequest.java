package com.mdtl.appforge.identity.dto.request;

import jakarta.validation.constraints.NotNull;

import java.util.Set;

public record AssignRolesRequest(@NotNull Set<String> roles) {
}
