package com.mdtl.appforge.reporting.mapper;

import com.mdtl.appforge.reporting.dto.request.AuditEventRequest;
import com.mdtl.appforge.reporting.dto.response.AuditLogResponse;
import com.mdtl.appforge.reporting.entity.AuditLogEntity;
import org.springframework.stereotype.Component;

@Component
public class AuditLogMapper {

    private final JsonCodec json;

    public AuditLogMapper(JsonCodec json) {
        this.json = json;
    }

    public AuditLogEntity toEntity(AuditEventRequest r) {
        AuditLogEntity e = new AuditLogEntity();
        e.setAction(r.action().trim());
        e.setEntityType(r.entityType().trim());
        e.setEntityId(r.entityId());
        e.setDetailsJson(json.write(r.details()));
        e.setSource(r.source());
        e.setOccurredAt(r.occurredAt());
        return e;
    }

    public AuditLogResponse toResponse(AuditLogEntity e) {
        return new AuditLogResponse(e.getId(), e.getTenantId(), e.getActor(), e.getAction(), e.getEntityType(),
                e.getEntityId(), json.readAny(e.getDetailsJson()), e.getSource(), e.getOccurredAt(), e.getCreatedAt());
    }
}
