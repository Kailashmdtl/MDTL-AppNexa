package com.mdtl.appforge.runtime.dto.response;

import java.time.Instant;
import java.util.List;

/** A site member (never contains the password hash). */
public record MemberResponse(
        Long id,
        Long appId,
        String email,
        String displayName,
        String status,
        List<String> roles,
        Instant createdAt,
        Instant lastLoginAt) {
}
