package com.mdtl.appforge.workflow.dto.response;

import com.mdtl.appforge.workflow.constants.RuleTrigger;
import com.mdtl.appforge.workflow.dto.request.RuleActionDto;

import java.time.Instant;
import java.util.List;

public record RuleResponse(Long id, String tenantId, Long applicationId, String name, String description,
                           RuleTrigger trigger, String key, String condition, List<RuleActionDto> actions,
                           int priority, boolean enabled, String createdBy, Instant createdAt, String updatedBy,
                           Instant updatedAt) {
}
