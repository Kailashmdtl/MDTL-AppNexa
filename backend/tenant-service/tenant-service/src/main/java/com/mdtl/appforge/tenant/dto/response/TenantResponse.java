package com.mdtl.appforge.tenant.dto.response;

import com.mdtl.appforge.tenant.constants.TenantStatus;

import java.time.Instant;

public record TenantResponse(
        Long id,
        String code,
        String name,
        TenantStatus status,
        String plan,
        String defaultLocale,
        String timezone,
        String logoUrl,
        String primaryColor,
        String createdBy,
        Instant createdAt,
        String updatedBy,
        Instant updatedAt) {
}
