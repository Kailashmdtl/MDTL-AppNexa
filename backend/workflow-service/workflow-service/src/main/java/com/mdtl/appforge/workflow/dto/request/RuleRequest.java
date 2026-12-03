package com.mdtl.appforge.workflow.dto.request;

import com.mdtl.appforge.workflow.constants.RuleTrigger;
import com.mdtl.appforge.workflow.validation.ValidExpression;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Create or update a business rule. key = entity or form key the rule applies to. */
public record RuleRequest(
        @NotNull Long applicationId,
        @NotBlank @Size(max = 150) String name,
        @Size(max = 1000) String description,
        @NotNull RuleTrigger trigger,
        @NotBlank @Size(max = 150) String key,
        @Size(max = 2000) @ValidExpression String condition,
        @NotEmpty @Size(max = 50) List<@Valid @NotNull RuleActionDto> actions,
        @Min(0) @Max(100000) Integer priority,
        Boolean enabled) {
}
