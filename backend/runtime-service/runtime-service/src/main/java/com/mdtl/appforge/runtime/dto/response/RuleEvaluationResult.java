package com.mdtl.appforge.runtime.dto.response;

import java.util.List;
import java.util.Map;

/**
 * Response of workflow-service rule evaluation. errors items may be plain strings or objects
 * like {field, message}; updatedData replaces the submitted data when present.
 */
public record RuleEvaluationResult(boolean valid, List<Object> errors, Map<String, Object> updatedData,
                                   List<Object> actionsToRun) {
}
