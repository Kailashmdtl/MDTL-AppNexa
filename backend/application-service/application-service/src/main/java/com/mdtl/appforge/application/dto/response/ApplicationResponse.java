package com.mdtl.appforge.application.dto.response;

import com.mdtl.appforge.application.constants.AppEnvironment;
import com.mdtl.appforge.application.constants.ApplicationStatus;

import java.time.Instant;

public record ApplicationResponse(
        Long id,
        String tenantId,
        String name,
        String slug,
        String description,
        String icon,
        String themeColor,
        String ownerId,
        ApplicationStatus status,
        int currentVersion,
        Instant publishedAt,
        String createdBy,
        Instant createdAt,
        String updatedBy,
        Instant updatedAt,
        String category,
        String targetUsers,
        AppEnvironment environment,
        String folder,
        String brand,
        String requirements,
        String template) {
}
