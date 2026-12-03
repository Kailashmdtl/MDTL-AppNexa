package com.mdtl.appforge.workflow.mapper;

import com.mdtl.appforge.workflow.dto.request.RuleRequest;
import com.mdtl.appforge.workflow.dto.response.RuleResponse;
import com.mdtl.appforge.workflow.entity.RuleEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class RuleMapper {

    public RuleEntity toEntity(RuleRequest r) {
        RuleEntity e = new RuleEntity();
        update(e, r);
        return e;
    }

    public void update(RuleEntity e, RuleRequest r) {
        e.setApplicationId(r.applicationId());
        e.setName(r.name().trim());
        e.setDescription(r.description());
        e.setTrigger(r.trigger());
        e.setEntityKey(r.key().trim());
        e.setCondition(StringUtils.hasText(r.condition()) ? r.condition().trim() : null);
        e.setActionsJson(JsonSupport.write(r.actions()));
        e.setPriority(r.priority() == null ? 100 : r.priority());
        e.setEnabled(r.enabled() == null || r.enabled());
    }

    public RuleResponse toResponse(RuleEntity e) {
        return new RuleResponse(e.getId(), e.getTenantId(), e.getApplicationId(), e.getName(), e.getDescription(),
                e.getTrigger(), e.getEntityKey(), e.getCondition(), JsonSupport.actions(e.getActionsJson()),
                e.getPriority(), e.isEnabled(), e.getCreatedBy(), e.getCreatedAt(), e.getUpdatedBy(),
                e.getUpdatedAt());
    }
}
