package com.mdtl.appforge.template.mapper;

import com.mdtl.appforge.template.dto.request.EntityModelRequest;
import com.mdtl.appforge.template.dto.request.FieldDefinition;
import com.mdtl.appforge.template.dto.request.RelationDefinition;
import com.mdtl.appforge.template.dto.response.EntityModelResponse;
import com.mdtl.appforge.template.entity.EntityModelEntity;
import com.mdtl.appforge.template.service.generator.EntityModel;
import org.springframework.stereotype.Component;

@Component
public class EntityModelMapper {

    public EntityModel toModel(EntityModelRequest r) {
        return new EntityModel(trim(r.name()), trim(r.tableName()), r.description(), r.fields(), r.relations());
    }

    public EntityModel toModel(EntityModelEntity e) {
        return new EntityModel(e.getName(), e.getTableName(), e.getDescription(),
                JsonSupport.readList(e.getFieldsJson(), FieldDefinition.class),
                JsonSupport.readList(e.getRelationsJson(), RelationDefinition.class));
    }

    public void apply(EntityModelEntity e, EntityModel m) {
        e.setName(m.name());
        e.setTableName(m.tableName());
        e.setDescription(m.description());
        e.setFieldsJson(JsonSupport.write(m.fields()));
        e.setRelationsJson(JsonSupport.write(m.relations()));
    }

    public EntityModelResponse toResponse(EntityModelEntity e) {
        EntityModel m = toModel(e);
        return new EntityModelResponse(e.getId(), e.getTenantId(), e.getApplicationId(), m.name(), m.tableName(),
                m.description(), m.fields(), m.relations(), e.getCreatedBy(), e.getCreatedAt(), e.getUpdatedBy(),
                e.getUpdatedAt());
    }

    private static String trim(String s) {
        return s == null ? null : s.trim();
    }
}
