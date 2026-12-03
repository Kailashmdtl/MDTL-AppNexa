package com.mdtl.appforge.application.dto.response;

import com.mdtl.appforge.application.constants.CollaboratorRole;

import java.time.Instant;

public record CollaboratorResponse(Long id, Long applicationId, String userId, String displayName,
                                   CollaboratorRole role, Instant createdAt) {
}
