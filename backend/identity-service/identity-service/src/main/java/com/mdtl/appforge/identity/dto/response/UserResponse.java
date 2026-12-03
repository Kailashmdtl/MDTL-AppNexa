package com.mdtl.appforge.identity.dto.response;

import java.time.Instant;
import java.util.List;

public record UserResponse(
        Long id,
        String tenantId,
        String username,
        String email,
        String displayName,
        boolean enabled,
        List<String> roles,
        Instant lastLoginAt,
        String createdBy,
        Instant createdAt,
        String updatedBy,
        Instant updatedAt) {
}
