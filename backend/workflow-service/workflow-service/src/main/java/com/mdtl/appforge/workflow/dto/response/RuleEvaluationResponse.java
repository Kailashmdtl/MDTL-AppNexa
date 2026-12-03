package com.mdtl.appforge.workflow.dto.response;

import java.util.List;
import java.util.Map;

public record RuleEvaluationResponse(boolean valid, List<RuleError> errors, Map<String, Object> updatedData,
                                     List<ActionToRun> actionsToRun, List<Long> matchedRuleIds) {
}
