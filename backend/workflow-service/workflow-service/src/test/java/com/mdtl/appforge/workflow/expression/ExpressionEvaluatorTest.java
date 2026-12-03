package com.mdtl.appforge.workflow.expression;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ExpressionEvaluatorTest {

    private final ExpressionEvaluator ev = new ExpressionEvaluator();

    private final Map<String, Object> data = data();

    private static Map<String, Object> data() {
        Map<String, Object> d = new HashMap<>();
        d.put("amount", 5000);
        d.put("price", 19.99);
        d.put("qty", "3");
        d.put("status", "OPEN");
        d.put("name", "Leave Request");
        d.put("approved", true);
        d.put("note", "");
        d.put("missingValue", null);
        d.put("tags", List.of("urgent", "hr"));
        d.put("empty", List.of());
        d.put("user", Map.of("role", "MANAGER", "id", "u1", "roles", List.of("MANAGER", "VIEWER")));
        d.put("items", List.of(Map.of("sku", "A1"), Map.of("sku", "B2")));
        return d;
    }

    private boolean t(String expr) {
        return ev.test(expr, data);
    }

    // ---------------------------------------------------------------- literals & refs

    @Test
    void blankExpressionIsTrue() {
        assertThat(ev.test(null, data)).isTrue();
        assertThat(ev.test("   ", data)).isTrue();
    }

    @Test
    void literals() {
        assertThat(ev.evaluate("42", data)).isEqualTo(new BigDecimal("42"));
        assertThat(ev.evaluate("-3.5", data)).isEqualTo(new BigDecimal("-3.5"));
        assertThat(ev.evaluate("'it\\'s'", data)).isEqualTo("it's");
        assertThat(ev.evaluate("\"double\"", data)).isEqualTo("double");
        assertThat(ev.evaluate("true", data)).isEqualTo(true);
        assertThat(ev.evaluate("null", data)).isNull();
        assertThat(ev.evaluate("[1, 'a', null]", data)).isEqualTo(java.util.Arrays.asList(
                new BigDecimal("1"), "a", null));
    }

    @Test
    void fieldReferencesAndNestedPaths() {
        assertThat(ev.evaluate("amount", data)).isEqualTo(5000);
        assertThat(ev.evaluate("user.role", data)).isEqualTo("MANAGER");
        assertThat(ev.evaluate("items.1.sku", data)).isEqualTo("B2");
        assertThat(ev.evaluate("items.9.sku", data)).isNull();
        assertThat(ev.evaluate("nope.deeper.still", data)).isNull();
        assertThat(ev.evaluate("amount.inner", data)).isNull();
    }

    // ---------------------------------------------------------------- comparisons

    @Test
    void numericComparisons() {
        assertThat(t("amount > 1000")).isTrue();
        assertThat(t("amount >= 5000")).isTrue();
        assertThat(t("amount < 5000")).isFalse();
        assertThat(t("amount <= 5000.0")).isTrue();
        assertThat(t("amount == 5000.00")).isTrue();
        assertThat(t("amount != 5000")).isFalse();
        assertThat(t("price > 19.98 && price < 20")).isTrue();
        assertThat(t("-1 < 0")).isTrue();
    }

    @Test
    void numericStringsAreCoerced() {
        assertThat(t("qty == 3")).isTrue();
        assertThat(t("qty > 2")).isTrue();
        assertThat(t("'10' > '9'")).isTrue();
    }

    @Test
    void stringComparisons() {
        assertThat(t("status == 'OPEN'")).isTrue();
        assertThat(t("status == \"open\"")).isFalse();
        assertThat(t("status != 'CLOSED'")).isTrue();
        assertThat(t("'apple' < 'banana'")).isTrue();
    }

    @Test
    void nullSemantics() {
        assertThat(t("missingValue == null")).isTrue();
        assertThat(t("unknownField == null")).isTrue();
        assertThat(t("amount == null")).isFalse();
        assertThat(t("unknownField > 5")).isFalse();
        assertThat(t("unknownField < 5")).isFalse();
        assertThat(t("null == null")).isTrue();
    }

    @Test
    void booleanComparisons() {
        assertThat(t("approved == true")).isTrue();
        assertThat(t("approved")).isTrue();
        assertThat(t("!approved")).isFalse();
        assertThat(t("approved == 'true'")).isTrue();
    }

    @Test
    void comparingIncompatibleTypesFails() {
        assertThatThrownBy(() -> t("tags > 1")).isInstanceOf(ExpressionException.class)
                .hasMessageContaining("Cannot compare");
        assertThatThrownBy(() -> t("status > 1")).isInstanceOf(ExpressionException.class);
    }

    // ---------------------------------------------------------------- logic

    @Test
    void logicalOperatorsAndPrecedence() {
        assertThat(t("amount > 1000 && status == 'OPEN'")).isTrue();
        assertThat(t("amount > 9000 || status == 'OPEN'")).isTrue();
        assertThat(t("amount > 9000 || status == 'X' && true")).isFalse();
        assertThat(t("true || false && false")).isTrue();
        assertThat(t("(true || false) && false")).isFalse();
        assertThat(t("!(amount > 9000)")).isTrue();
        assertThat(t("!!approved")).isTrue();
        assertThat(t("!amount == 1")).isTrue();
    }

    @Test
    void shortCircuitSkipsErrors() {
        assertThat(t("false && tags > 1")).isFalse();
        assertThat(t("true || tags > 1")).isTrue();
    }

    @Test
    void truthiness() {
        assertThat(t("note")).isFalse();
        assertThat(t("name")).isTrue();
        assertThat(t("empty")).isFalse();
        assertThat(t("tags")).isTrue();
        assertThat(t("0")).isFalse();
        assertThat(t("missingValue")).isFalse();
    }

    // ---------------------------------------------------------------- in / contains / functions

    @Test
    void inOperator() {
        assertThat(t("status in ['OPEN', 'PENDING']")).isTrue();
        assertThat(t("status in ['CLOSED']")).isFalse();
        assertThat(t("amount in [100, 5000]")).isTrue();
        assertThat(t("'hr' in tags")).isTrue();
        assertThat(t("user.role in ['ADMIN', 'MANAGER']")).isTrue();
        assertThat(t("status in []")).isFalse();
        assertThat(t("status in unknownList")).isFalse();
        assertThat(t("'Req' in name")).isTrue();
        assertThatThrownBy(() -> t("status in 5")).isInstanceOf(ExpressionException.class);
    }

    @Test
    void containsOperator() {
        assertThat(t("name contains 'Leave'")).isTrue();
        assertThat(t("name contains 'leave'")).isFalse();
        assertThat(t("tags contains 'urgent'")).isTrue();
        assertThat(t("user.roles contains 'VIEWER'")).isTrue();
        assertThat(t("unknownField contains 'x'")).isFalse();
        assertThat(t("user contains 'role'")).isTrue();
        assertThatThrownBy(() -> t("amount contains 5")).isInstanceOf(ExpressionException.class);
    }

    @Test
    void functions() {
        assertThat(t("isEmpty(note)")).isTrue();
        assertThat(t("isEmpty(missingValue)")).isTrue();
        assertThat(t("isEmpty(unknownField)")).isTrue();
        assertThat(t("isEmpty(empty)")).isTrue();
        assertThat(t("isEmpty(name)")).isFalse();
        assertThat(t("!isEmpty(tags)")).isTrue();
        assertThat(t("isEmpty('   ')")).isTrue();
        assertThat(t("length(tags) == 2")).isTrue();
        assertThat(t("length(name) > 5")).isTrue();
        assertThat(t("lower(status) == 'open'")).isTrue();
        assertThat(t("upper('a') == 'A'")).isTrue();
    }

    @Test
    void complexRealWorldCondition() {
        assertThat(t("(amount > 1000 && user.role in ['MANAGER','ADMIN']) || (isEmpty(note) && !approved)"))
                .isTrue();
        assertThat(t("status == 'OPEN' && tags contains 'urgent' && !isEmpty(name) && qty >= 3")).isTrue();
    }

    @Test
    void whitespaceAndNewlinesAreIgnored() {
        assertThat(t("  amount\n>\t1000  ")).isTrue();
    }

    // ---------------------------------------------------------------- syntax errors

    @ParameterizedTest
    @ValueSource(strings = {
            "amount >", "&& true", "(amount > 1", "amount > 1)", "status == 'unterminated",
            "[1, 2", "amount = 5", "amount & 1", "amount | 1", "1abc", "isEmpty()", "isEmpty(a, b)",
            "amount >> 1", "user.", "'bad \\q escape'", "amount 5", "- x"
    })
    void invalidSyntaxIsRejected(String expr) {
        assertThatThrownBy(() -> ev.validate(expr)).isInstanceOf(ExpressionException.class);
    }

    @Test
    void validateAcceptsGoodExpressions() {
        ev.validate("amount > 5 && user.role in ['A'] || isEmpty(note)");
        ev.validate(null);
        ev.validate("");
    }

    @Test
    void errorMessageHasPosition() {
        assertThatThrownBy(() -> ev.validate("amount > 5 ;"))
                .isInstanceOf(ExpressionException.class).hasMessageContaining("position 11");
    }

    // ---------------------------------------------------------------- malicious input

    @ParameterizedTest
    @ValueSource(strings = {
            "T(java.lang.Runtime).getRuntime().exec('calc')",
            "java.lang.System.exit(0)",
            "#{7*7}",
            "${user.password}",
            "new java.io.File('/etc/passwd')",
            "Runtime.getRuntime()",
            "getClass()",
            "user.getClass().forName('x')",
            "amount; DROP TABLE workflow_rules",
            "amount == 1 /* comment */",
            "eval('1')",
            "a = 1",
            "@bean",
            "amount`ls`",
            "process.exit()",
            "''.constructor.constructor('alert(1)')()",
            "amount ? 1 : 0"
    })
    void maliciousOrUnsupportedInputIsRejected(String expr) {
        assertThatThrownBy(() -> ev.evaluate(expr, data)).isInstanceOf(ExpressionException.class);
    }

    @Test
    void reflectionLikePathsResolveOnlyMapKeys() {
        assertThat(ev.evaluate("user.class", data)).isNull();
        assertThat(ev.evaluate("name.bytes", data)).isNull();
        assertThat(ev.evaluate("__proto__.polluted", data)).isNull();
        assertThat(ev.evaluate("tags.size", data)).isNull();
        assertThat(ev.evaluate("this.amount", data)).isNull();
    }

    @Test
    void tooLongExpressionIsRejected() {
        String expr = "amount > 1 && ".repeat(200) + "true";
        assertThatThrownBy(() -> ev.validate(expr)).isInstanceOf(ExpressionException.class)
                .hasMessageContaining("longer");
    }

    @Test
    void tooManyTokensIsRejected() {
        String expr = "1" + " || 1".repeat(300);
        assertThat(expr.length()).isLessThan(ExpressionEvaluator.MAX_LENGTH);
        assertThatThrownBy(() -> ev.validate(expr)).isInstanceOf(ExpressionException.class)
                .hasMessageContaining("tokens");
    }

    @Test
    void deepNestingIsRejectedWithoutStackOverflow() {
        String parens = "(".repeat(500) + "1" + ")".repeat(500);
        assertThatThrownBy(() -> ev.validate(parens)).isInstanceOf(ExpressionException.class);
        String nots = "!".repeat(1000) + "true";
        assertThatThrownBy(() -> ev.validate(nots)).isInstanceOf(ExpressionException.class);
        String lists = "[".repeat(400) + "]".repeat(400);
        assertThatThrownBy(() -> ev.validate(lists)).isInstanceOf(ExpressionException.class);
    }

    @Test
    void depthLimitApplies() {
        String parens = "(".repeat(40) + "1" + ")".repeat(40);
        assertThatThrownBy(() -> ev.validate(parens)).isInstanceOf(ExpressionException.class)
                .hasMessageContaining("nested");
    }

    @Test
    void moderateNestingIsFine() {
        assertThat(ev.test("(".repeat(20) + "true" + ")".repeat(20), data)).isTrue();
    }

    @Test
    void nonFiniteNumbersInDataAreRejected() {
        Map<String, Object> d = Map.of("x", Double.NaN);
        assertThatThrownBy(() -> ev.test("x > 1", d)).isInstanceOf(ExpressionException.class);
    }

    @Test
    void nullContextIsAllowed() {
        assertThat(ev.test("x == null", null)).isTrue();
    }
}
