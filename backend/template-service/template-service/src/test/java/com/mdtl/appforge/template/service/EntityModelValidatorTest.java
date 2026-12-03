package com.mdtl.appforge.template.service;

import com.mdtl.appforge.template.constants.FieldType;
import com.mdtl.appforge.template.constants.RelationType;
import com.mdtl.appforge.template.dto.request.FieldDefinition;
import com.mdtl.appforge.template.dto.request.RelationDefinition;
import com.mdtl.appforge.template.service.generator.EntityModel;
import com.mdtl.appforge.template.validation.EntityModelValidator;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class EntityModelValidatorTest {

    @Test
    void validModelHasNoErrors() {
        EntityModel m = new EntityModel("Employee", null, null,
                List.of(FieldDefinition.of("firstName", FieldType.STRING),
                        new FieldDefinition("status", FieldType.ENUM, "Status", List.of("ACTIVE", "LEFT"), true,
                                false, null, null, null, null, null)),
                List.of(new RelationDefinition("department", RelationType.MANY_TO_ONE, "Employee", false)));
        assertThat(EntityModelValidator.validate(m)).isEmpty();
        assertThat(m.tableName()).isEqualTo("employee");
    }

    @Test
    void rejectsBadAndReservedNames() {
        assertThat(errors(new EntityModel("employee", null, null, null, null))).anyMatch(e -> e.contains("upper-case"));
        assertThat(errors(new EntityModel("Order", null, null, null, null))).anyMatch(e -> e.contains("reserved"));
        assertThat(errors(new EntityModel("User", null, null, null, null))).anyMatch(e -> e.contains("reserved"));
        assertThat(errors(new EntityModel("Emp", "Emp-Table", null, null, null)))
                .anyMatch(e -> e.contains("Table name"));
        assertThat(errors(entityWith(FieldDefinition.of("class", FieldType.STRING))))
                .anyMatch(e -> e.contains("reserved"));
        assertThat(errors(entityWith(FieldDefinition.of("select", FieldType.STRING))))
                .anyMatch(e -> e.contains("reserved"));
        assertThat(errors(entityWith(FieldDefinition.of("first-name", FieldType.STRING))))
                .anyMatch(e -> e.contains("lower-case"));
        assertThat(errors(entityWith(FieldDefinition.of("id", FieldType.LONG))))
                .anyMatch(e -> e.contains("id column"));
        assertThat(EntityModelValidator.isReserved("WHERE")).isTrue();
        assertThat(EntityModelValidator.isReserved("salary")).isFalse();
    }

    @Test
    void rejectsInconsistentConstraints() {
        assertThat(errors(entityWith(FieldDefinition.of("a", FieldType.STRING), FieldDefinition.of("a", FieldType.LONG))))
                .anyMatch(e -> e.contains("more than once"));
        assertThat(errors(entityWith(new FieldDefinition("age", FieldType.INTEGER, null, null, false, false,
                BigDecimal.TEN, BigDecimal.ONE, null, null, null)))).anyMatch(e -> e.contains("min is greater"));
        assertThat(errors(entityWith(new FieldDefinition("age", FieldType.INTEGER, null, null, false, false,
                null, null, null, 5, null)))).anyMatch(e -> e.contains("text fields"));
        assertThat(errors(entityWith(new FieldDefinition("code", FieldType.STRING, null, null, false, false,
                null, null, null, null, "[a-")))).anyMatch(e -> e.contains("regular expression"));
        assertThat(errors(entityWith(FieldDefinition.of("kind", FieldType.ENUM))))
                .anyMatch(e -> e.contains("at least one value"));
        assertThat(errors(entityWith(new FieldDefinition("kind", FieldType.ENUM, null, List.of("ok"), false, false,
                null, null, null, null, null)))).anyMatch(e -> e.contains("UPPER_CASE"));
    }

    @Test
    void validateAllChecksRelationTargetsAndDuplicates() {
        EntityModel a = new EntityModel("Employee", null, null, null,
                List.of(new RelationDefinition("dept", RelationType.MANY_TO_ONE, "Department", false)));
        assertThat(EntityModelValidator.validateAll(List.of(a))).anyMatch(e -> e.contains("unknown entity Department"));
        assertThat(EntityModelValidator.validateAll(List.of(a, new EntityModel("Department", null, null, null, null))))
                .isEmpty();
        assertThat(EntityModelValidator.validateAll(List.of(new EntityModel("Skill", null, null, null, null),
                new EntityModel("Skill", null, null, null, null)))).anyMatch(e -> e.contains("more than once"));
    }

    private static List<String> errors(EntityModel m) {
        return EntityModelValidator.validate(m);
    }

    private static EntityModel entityWith(FieldDefinition... fields) {
        return new EntityModel("Employee", null, null, List.of(fields), null);
    }
}
