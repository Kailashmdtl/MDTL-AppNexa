package com.mdtl.appforge.workflow.dto.response;

import com.mdtl.appforge.workflow.constants.WorkflowStatus;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record WorkflowInstanceResponse(Long id, String tenantId, Long definitionId, int definitionVersion,
                                       Long applicationId, String recordRef, Map<String, Object> data,
                                       WorkflowStatus status, String currentStep, String approverRole,
                                       String approverUserId, String startedBy, Instant startedAt,
                                       Instant completedAt, List<WorkflowHistoryResponse> history) {
}
