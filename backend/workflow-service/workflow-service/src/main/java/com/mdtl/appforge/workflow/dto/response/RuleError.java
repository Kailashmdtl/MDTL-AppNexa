package com.mdtl.appforge.workflow.dto.response;

public record RuleError(Long ruleId, String ruleName, String field, String message) {
}
