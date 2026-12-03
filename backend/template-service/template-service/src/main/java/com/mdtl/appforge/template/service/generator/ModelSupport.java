package com.mdtl.appforge.template.service.generator;

import com.mdtl.appforge.template.constants.FieldType;
import com.mdtl.appforge.template.constants.RelationType;
import com.mdtl.appforge.template.dto.request.FieldDefinition;
import com.mdtl.appforge.template.dto.request.RelationDefinition;

import java.util.*;

/** Lookups shared by all generators: entities by name, relation columns, join tables, back references. */
public final class ModelSupport {

    private final Map<String, EntityModel> byName = new LinkedHashMap<>();

    public ModelSupport(Collection<EntityModel> models) {
        models.forEach(m -> byName.put(m.name(), m));
    }

    public Collection<EntityModel> entities() {
        return byName.values();
    }

    public EntityModel entity(String name) {
        EntityModel m = byName.get(name);
        if (m == null) {
            for (EntityModel e : byName.values()) {
                if (e.name().equalsIgnoreCase(name)) {
                    return e;
                }
            }
            throw new IllegalArgumentException("Unknown entity " + name);
        }
        return m;
    }

    /** Foreign key column of a to-one relation: department -> department_id. */
    public static String fkColumn(RelationDefinition r) {
        return Naming.snake(r.name()) + "_id";
    }

    /** MANY_TO_ONE on the target that points back at owner (used as mappedBy for ONE_TO_MANY). */
    public Optional<RelationDefinition> backReference(EntityModel owner, RelationDefinition oneToMany) {
        return entity(oneToMany.targetEntity()).relations().stream()
                .filter(r -> r.type() == RelationType.MANY_TO_ONE && r.targetEntity().equalsIgnoreCase(owner.name()))
                .findFirst();
    }

    /** FK column placed on the target table for a ONE_TO_MANY without back reference. */
    public static String oneToManyColumn(EntityModel owner) {
        return Naming.snake(owner.name()) + "_id";
    }

    public static String joinTable(EntityModel owner, RelationDefinition r) {
        return owner.tableName() + "_" + Naming.snake(r.name());
    }

    public static String joinOwnerColumn(EntityModel owner) {
        return Naming.snake(owner.name()) + "_id";
    }

    public static String joinTargetColumn(EntityModel owner, RelationDefinition r) {
        String c = Naming.snake(r.targetEntity()) + "_id";
        return c.equals(joinOwnerColumn(owner)) ? Naming.snake(r.name()) + "_id" : c;
    }

    public static List<RelationDefinition> toOne(EntityModel m) {
        return m.relations().stream().filter(r -> r.type().isToOne()).toList();
    }

    public static String enumName(FieldDefinition f) {
        return f.enumName() != null ? f.enumName() : Naming.upperFirst(f.name());
    }

    /** Distinct enums used by all entities: enum name -> values. */
    public Map<String, List<String>> enums() {
        Map<String, List<String>> enums = new TreeMap<>();
        for (EntityModel m : byName.values()) {
            for (FieldDefinition f : m.fields()) {
                if (f.type() == FieldType.ENUM) {
                    enums.putIfAbsent(enumName(f), f.enumValues() == null ? List.of() : f.enumValues());
                }
            }
        }
        return enums;
    }

    /** Java string literal content (without the surrounding quotes). */
    public static String javaString(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    /** Single-quoted TypeScript / SQL literal content. */
    public static String singleQuoted(String s) {
        return s.replace("\\", "\\\\").replace("'", "\\'");
    }

    public static String apiPath(EntityModel m) {
        return "/api/v1/" + Naming.kebab(Naming.plural(m.name()));
    }
}
