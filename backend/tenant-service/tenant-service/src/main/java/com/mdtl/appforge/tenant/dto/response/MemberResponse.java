package com.mdtl.appforge.tenant.dto.response;

import com.mdtl.appforge.tenant.constants.MemberRole;

import java.time.Instant;

public record MemberResponse(
        Long id,
        Long workspaceId,
        String userId,
        MemberRole role,
        String createdBy,
        Instant createdAt,
        Instant updatedAt) {
}
