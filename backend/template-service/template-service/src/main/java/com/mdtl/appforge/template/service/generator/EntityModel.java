package com.mdtl.appforge.template.service.generator;

import com.mdtl.appforge.template.dto.request.FieldDefinition;
import com.mdtl.appforge.template.dto.request.RelationDefinition;

import java.util.List;

/** In-memory entity model used by the JDL parser, the validator and the generators. */
public record EntityModel(String name, String tableName, String description, List<FieldDefinition> fields,
                          List<RelationDefinition> relations) {

    public EntityModel {
        fields = fields == null ? List.of() : List.copyOf(fields);
        relations = relations == null ? List.of() : List.copyOf(relations);
        if (tableName == null || tableName.isBlank()) {
            tableName = Naming.snake(name);
        }
    }
}
