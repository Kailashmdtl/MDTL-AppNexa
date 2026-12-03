package com.mdtl.appforge.workflow.dto.request;

import com.mdtl.appforge.workflow.validation.ValidExpression;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * One approval step. Exactly one of approverRole / approverUserId. If condition is false the step is skipped.
 * onApprove: next step name, or "END" to finish APPROVED (null = the following step in the list, END after the last).
 * onReject: step name to send the request back to, or null / "END" to finish REJECTED.
 */
public record WorkflowStepDto(
        @NotBlank @Size(max = 100) String name,
        @Size(max = 64) String approverRole,
        @Size(max = 64) String approverUserId,
        @Size(max = 2000) @ValidExpression String condition,
        @Size(max = 100) String onApprove,
        @Size(max = 100) String onReject) {
}
