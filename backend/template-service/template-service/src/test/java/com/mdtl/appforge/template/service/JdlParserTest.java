package com.mdtl.appforge.template.service;

import com.mdtl.appforge.template.constants.FieldType;
import com.mdtl.appforge.template.constants.RelationType;
import com.mdtl.appforge.template.dto.request.FieldDefinition;
import com.mdtl.appforge.template.dto.request.RelationDefinition;
import com.mdtl.appforge.template.service.generator.EntityModel;
import com.mdtl.appforge.template.service.jdl.JdlParseException;
import com.mdtl.appforge.template.service.jdl.JdlParser;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JdlParserTest {

    @Test
    void parsesExampleFromSpec() {
        List<EntityModel> models = JdlParser.parse("""
                entity Employee { name String required maxlength(100), salary BigDecimal min(0) }
                entity Department { name String }
                relationship ManyToOne { Employee{department} to Department }
                """);

        assertThat(models).extracting(EntityModel::name).containsExactly("Employee", "Department");
        EntityModel emp = models.get(0);
        assertThat(emp.tableName()).isEqualTo("employee");
        FieldDefinition name = emp.fields().get(0);
        assertThat(name.type()).isEqualTo(FieldType.STRING);
        assertThat(name.required()).isTrue();
        assertThat(name.maxLength()).isEqualTo(100);
        assertThat(emp.fields().get(1).type()).isEqualTo(FieldType.DECIMAL);
        assertThat(emp.fields().get(1).min()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(emp.relations()).containsExactly(
                new RelationDefinition("department", RelationType.MANY_TO_ONE, "Department", false));
    }

    @Test
    void parsesEnumsCommentsTableNamesPatternsAndAllTypes() {
        List<EntityModel> models = JdlParser.parse("""
                /* block comment */
                // line comment
                entity LeaveRequest (leave_requests) {
                  code String unique pattern(/^[A-Z]{3}-\\d+$/)
                  note TextBlob
                  days Integer min(1) max(30)
                  big Long
                  approved Boolean
                  fromDate LocalDate required
                  createdOn Instant
                  status LeaveStatus required
                  email String pattern("^.+@.+$") minlength(3)
                }
                enum LeaveStatus { DRAFT, APPROVED (Approved), REJECTED }
                paginate LeaveRequest with pagination
                """);

        EntityModel m = models.get(0);
        assertThat(m.tableName()).isEqualTo("leave_requests");
        assertThat(m.fields()).extracting(FieldDefinition::type).containsExactly(FieldType.STRING, FieldType.TEXT,
                FieldType.INTEGER, FieldType.LONG, FieldType.BOOLEAN, FieldType.DATE, FieldType.DATETIME,
                FieldType.ENUM, FieldType.STRING);
        assertThat(m.fields().get(0).pattern()).isEqualTo("^[A-Z]{3}-\\d+$");
        assertThat(m.fields().get(0).unique()).isTrue();
        assertThat(m.fields().get(2).max()).isEqualByComparingTo("30");
        FieldDefinition status = m.fields().get(7);
        assertThat(status.enumName()).isEqualTo("LeaveStatus");
        assertThat(status.enumValues()).containsExactly("DRAFT", "APPROVED", "REJECTED");
        assertThat(m.fields().get(8).pattern()).isEqualTo("^.+@.+$");
        assertThat(m.fields().get(8).minLength()).isEqualTo(3);
    }

    @Test
    void oneToManyWithBackReferenceAddsManyToOneOnTarget() {
        List<EntityModel> models = JdlParser.parse("""
                entity Department { name String }
                entity Employee
                entity Skill
                relationship OneToMany { Department{employees} to Employee{department required} }
                relationship ManyToMany { Employee to Skill }
                relationship OneToOne { Employee{badge} to Skill }
                """);
        EntityModel dept = models.get(0);
        EntityModel emp = models.get(1);
        assertThat(dept.relations()).containsExactly(
                new RelationDefinition("employees", RelationType.ONE_TO_MANY, "Employee", false));
        assertThat(emp.relations()).containsExactly(
                new RelationDefinition("department", RelationType.MANY_TO_ONE, "Department", true),
                new RelationDefinition("skills", RelationType.MANY_TO_MANY, "Skill", false),
                new RelationDefinition("badge", RelationType.ONE_TO_ONE, "Skill", false));
    }

    @Test
    void reportsLineOfErrors() {
        assertThatThrownBy(() -> JdlParser.parse("entity A {\n  name Foo\n}"))
                .isInstanceOf(JdlParseException.class).hasMessageContaining("Line 2").hasMessageContaining("Foo");
        assertThatThrownBy(() -> JdlParser.parse("entity A { name String\n"))
                .isInstanceOf(JdlParseException.class).hasMessageContaining("missing '}'");
        assertThatThrownBy(() -> JdlParser.parse("entity A\nrelationship ManyToOne { A to B }"))
                .hasMessageContaining("Line 2").hasMessageContaining("undeclared entity B");
        assertThatThrownBy(() -> JdlParser.parse("entity A\nrelationship SomeToSome { A to A }"))
                .hasMessageContaining("unknown relationship type");
        assertThatThrownBy(() -> JdlParser.parse("entity A { n String maxlength(x) }"))
                .hasMessageContaining("expected number");
        assertThatThrownBy(() -> JdlParser.parse("entity A\nentity A")).hasMessageContaining("declared twice");
        assertThatThrownBy(() -> JdlParser.parse("// nothing")).hasMessageContaining("no entity");
        assertThatThrownBy(() -> JdlParser.parse("entity A { n String # }"))
                .hasMessageContaining("unexpected character");
    }
}
