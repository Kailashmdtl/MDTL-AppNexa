package com.mdtl.appforge.integration.dto.response;

import com.mdtl.appforge.integration.constants.EmailStatus;

import java.time.Instant;
import java.util.List;

public record EmailLogResponse(
        Long id,
        Long templateId,
        List<String> to,
        String subject,
        EmailStatus status,
        String error,
        String createdBy,
        Instant createdAt,
        Instant sentAt) {
}
