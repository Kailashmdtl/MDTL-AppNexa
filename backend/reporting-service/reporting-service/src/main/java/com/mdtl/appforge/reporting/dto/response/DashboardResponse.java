package com.mdtl.appforge.reporting.dto.response;

import com.mdtl.appforge.reporting.dto.request.DashboardLayout;

import java.time.Instant;

public record DashboardResponse(
        Long id,
        String tenantId,
        Long applicationId,
        String name,
        String description,
        DashboardLayout layout,
        String createdBy,
        Instant createdAt,
        String updatedBy,
        Instant updatedAt) {
}
