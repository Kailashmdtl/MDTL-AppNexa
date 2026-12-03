package com.mdtl.appforge.datasource.service;

import com.mdtl.appforge.datasource.dto.request.QueryParameter;
import com.mdtl.appforge.datasource.exception.BusinessRuleException;
import com.mdtl.appforge.datasource.service.execution.ParameterResolver;
import com.mdtl.appforge.datasource.service.execution.SqlTemplate;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SqlTemplateTest {

    @Test
    void placeholdersBecomeQuestionMarksInOrder() {
        SqlTemplate.ParsedSql p = SqlTemplate.parse(
                "select * from t where a = {{ input1.value }} and b > {{min}} or c = {{min}}");
        assertThat(p.sql()).isEqualTo("select * from t where a = ? and b > ? or c = ?");
        assertThat(p.parameterNames()).containsExactly("input1.value", "min", "min");
    }

    @Test
    void placeholdersInLiteralsAndCommentsAreNotParameters() {
        SqlTemplate.ParsedSql p = SqlTemplate.parse(
                "select '{{x}}', 'it''s {{y}}' -- {{z}}\n from t /* {{w}} */ where id = {{id}}");
        assertThat(p.parameterNames()).containsExactly("id");
        assertThat(p.sql()).contains("'{{x}}'").endsWith("where id = ?");
    }

    @Test
    void injectionAttemptStaysAValue() {
        SqlTemplate.ParsedSql p = SqlTemplate.parse("select * from users where name = {{name}}");
        ParameterResolver r = new ParameterResolver(List.of(), Map.of("name", "x' or '1'='1"));
        assertThat(p.sql()).doesNotContain("or '1'");
        assertThat(r.resolve("name")).isEqualTo("x' or '1'='1");
    }

    @Test
    void invalidOrUnclosedPlaceholderIsRejected() {
        assertThatThrownBy(() -> SqlTemplate.parse("select {{a b}}")).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> SqlTemplate.parse("select {{a")).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void readOnlyDetection() {
        assertThat(SqlTemplate.isReadOnlyStatement("SELECT * FROM t;")).isTrue();
        assertThat(SqlTemplate.isReadOnlyStatement("with x as (select 1 a) select a from x")).isTrue();
        assertThat(SqlTemplate.isReadOnlyStatement("select 'delete' from t")).isTrue();
        assertThat(SqlTemplate.isReadOnlyStatement("delete from t")).isFalse();
        assertThat(SqlTemplate.isReadOnlyStatement("select 1; drop table t")).isFalse();
        assertThat(SqlTemplate.isReadOnlyStatement("select * into t2 from t")).isFalse();
        assertThat(SqlTemplate.isReadOnlyStatement("with x as (select 1 a) delete from t")).isFalse();
    }

    @Test
    void resolverUsesDefaultsRequiredAndTypes() {
        ParameterResolver r = new ParameterResolver(List.of(
                new QueryParameter("limit", "number", 10, false),
                new QueryParameter("q", "string", null, true),
                new QueryParameter("n", "number", null, false)),
                Map.of("n", "42.5"));
        assertThat(r.resolve("limit")).isEqualTo(10);
        assertThat(r.resolve("n")).isEqualTo(new BigDecimal("42.5"));
        assertThatThrownBy(() -> r.resolve("q")).hasMessageContaining("required");
        assertThatThrownBy(() -> r.resolve("undeclared")).hasMessageContaining("Missing value");
        assertThatThrownBy(() -> new ParameterResolver(null, Map.of("l", List.of(1))).resolve("l"))
                .hasMessageContaining("single value");
    }
}
