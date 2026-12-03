package com.mdtl.appforge.template.dto.response;

import com.mdtl.appforge.template.dto.request.FieldDefinition;
import com.mdtl.appforge.template.dto.request.RelationDefinition;

import java.time.Instant;
import java.util.List;

public record EntityModelResponse(
        Long id,
        String tenantId,
        Long applicationId,
        String name,
        String tableName,
        String description,
        List<FieldDefinition> fields,
        List<RelationDefinition> relations,
        String createdBy,
        Instant createdAt,
        String updatedBy,
        Instant updatedAt) {
}
