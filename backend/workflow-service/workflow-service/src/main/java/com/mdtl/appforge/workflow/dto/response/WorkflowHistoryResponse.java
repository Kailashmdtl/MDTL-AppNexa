package com.mdtl.appforge.workflow.dto.response;

import com.mdtl.appforge.workflow.constants.Decision;

import java.time.Instant;

public record WorkflowHistoryResponse(String step, String actor, Decision decision, String comment,
                                      Instant actedAt) {
}
