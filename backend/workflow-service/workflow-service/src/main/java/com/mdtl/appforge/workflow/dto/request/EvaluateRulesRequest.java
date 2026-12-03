package com.mdtl.appforge.workflow.dto.request;

import com.mdtl.appforge.workflow.constants.RuleTrigger;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.Map;

/** execute=true also dispatches side-effect actions (email, webhook, start workflow) when the data is valid. */
public record EvaluateRulesRequest(
        @NotNull Long applicationId,
        @NotNull RuleTrigger trigger,
        @NotBlank String key,
        Map<String, Object> data,
        Boolean execute) {
}
