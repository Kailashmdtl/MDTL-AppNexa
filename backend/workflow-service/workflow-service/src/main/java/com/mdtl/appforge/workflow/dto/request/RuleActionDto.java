package com.mdtl.appforge.workflow.dto.request;

import com.mdtl.appforge.workflow.constants.ActionType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Map;

/**
 * One rule action. SET_FIELD uses field + value; VALIDATE_FAIL uses message (and optional field);
 * SEND_EMAIL uses params {to, subject, body}; CALL_WEBHOOK uses params {url, method, payload};
 * START_WORKFLOW uses params {definitionId, recordRef}.
 */
public record RuleActionDto(
        @NotNull ActionType type,
        @Size(max = 150) String field,
        Object value,
        @Size(max = 1000) String message,
        Map<String, Object> params) {
}
