package com.mdtl.appforge.workflow.dto.response;

import com.mdtl.appforge.workflow.dto.request.WorkflowStepDto;

import java.time.Instant;
import java.util.List;

public record WorkflowDefinitionResponse(Long id, String tenantId, Long applicationId, String name,
                                         String description, String key, List<WorkflowStepDto> steps, int version,
                                         boolean active, String createdBy, Instant createdAt, String updatedBy,
                                         Instant updatedAt) {
}
