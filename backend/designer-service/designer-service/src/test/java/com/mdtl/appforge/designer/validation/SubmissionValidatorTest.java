package com.mdtl.appforge.designer.validation;

import com.mdtl.appforge.designer.dto.response.SubmissionValidationResponse;
import com.mdtl.appforge.designer.dto.response.SubmissionValidationResponse.FieldError;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

class SubmissionValidatorTest {

    private final JsonMapper json = JsonMapper.builder().build();
    private final SubmissionValidator validator = new SubmissionValidator();

    private static final String SCHEMA = """
            {"components":[
              {"type":"textfield","key":"name","label":"Name",
               "validate":{"required":true,"minLength":2,"maxLength":10}},
              {"type":"number","key":"age","label":"Age","validate":{"min":18,"max":65}},
              {"type":"email","key":"email","label":"Email"},
              {"type":"textfield","key":"code","label":"Code",
               "validate":{"pattern":"[A-Z]{3}-\\\\d{2}","customMessage":"Use AAA-00"}},
              {"type":"select","key":"dept","label":"Dept","data":{"values":[{"label":"IT","value":"it"},{"label":"HR","value":"hr"}]}},
              {"type":"checkbox","key":"agree","label":"Agree","validate":{"required":true}},
              {"type":"panel","key":"p1","components":[
                 {"type":"textfield","key":"reason","label":"Reason","validate":{"required":true},
                  "conditional":{"show":true,"when":"dept","eq":"hr"}}
              ]},
              {"type":"datagrid","key":"items","label":"Items","validate":{"minLength":1},"components":[
                 {"type":"number","key":"qty","label":"Qty","validate":{"required":true,"min":1}}
              ]},
              {"type":"datetime","key":"start","label":"Start"},
              {"type":"button","key":"submit","label":"Submit"}
            ]}
            """;

    private SubmissionValidationResponse run(String data) {
        return validator.validate(json.readTree(SCHEMA), json.readTree("{\"data\":" + data + "}"));
    }

    private static boolean has(SubmissionValidationResponse r, String field, String rule) {
        return r.errors().stream().anyMatch(e -> e.field().equals(field) && e.rule().equals(rule));
    }

    @Test
    void validSubmissionPasses() {
        SubmissionValidationResponse r = run("""
                {"name":"Anna","age":30,"email":"a@b.com","code":"ABC-12","dept":"it","agree":true,
                 "items":[{"qty":2}],"start":"2026-01-31"}""");
        assertThat(r.errors()).isEmpty();
        assertThat(r.valid()).isTrue();
    }

    @Test
    void requiredFieldsReported() {
        SubmissionValidationResponse r = run("{\"name\":\"  \",\"agree\":false,\"items\":[{}]}");
        assertThat(r.valid()).isFalse();
        assertThat(has(r, "name", "required")).isTrue();
        assertThat(has(r, "agree", "required")).isTrue();
        assertThat(has(r, "items[0].qty", "required")).isTrue();
    }

    @Test
    void lengthRules() {
        assertThat(has(run("{\"name\":\"A\",\"agree\":true}"), "name", "minLength")).isTrue();
        assertThat(has(run("{\"name\":\"ABCDEFGHIJK\",\"agree\":true}"), "name", "maxLength")).isTrue();
    }

    @Test
    void numberRangeAndType() {
        assertThat(has(run("{\"name\":\"Ann\",\"agree\":true,\"age\":17}"), "age", "min")).isTrue();
        assertThat(has(run("{\"name\":\"Ann\",\"agree\":true,\"age\":\"66\"}"), "age", "max")).isTrue();
        assertThat(has(run("{\"name\":\"Ann\",\"agree\":true,\"age\":\"x\"}"), "age", "type")).isTrue();
        assertThat(run("{\"name\":\"Ann\",\"agree\":true,\"age\":\"40\"}").valid()).isTrue();
    }

    @Test
    void patternUsesCustomMessage() {
        SubmissionValidationResponse r = run("{\"name\":\"Ann\",\"agree\":true,\"code\":\"abc-12\"}");
        assertThat(r.errors()).containsExactly(new FieldError("code", "pattern", "Use AAA-00"));
    }

    @Test
    void emailAndDateFormats() {
        SubmissionValidationResponse r = run("{\"name\":\"Ann\",\"agree\":true,\"email\":\"nope\",\"start\":\"31/01\"}");
        assertThat(has(r, "email", "type")).isTrue();
        assertThat(has(r, "start", "type")).isTrue();
    }

    @Test
    void selectValueMustBeAnOption() {
        assertThat(has(run("{\"name\":\"Ann\",\"agree\":true,\"dept\":\"ops\"}"), "dept", "values")).isTrue();
    }

    @Test
    void conditionalFieldOnlyValidatedWhenShown() {
        assertThat(run("{\"name\":\"Ann\",\"agree\":true,\"dept\":\"it\"}").valid()).isTrue();
        assertThat(has(run("{\"name\":\"Ann\",\"agree\":true,\"dept\":\"hr\"}"), "reason", "required")).isTrue();
    }

    @Test
    void datagridRowRules() {
        SubmissionValidationResponse r = run("{\"name\":\"Ann\",\"agree\":true,\"items\":[{\"qty\":5},{\"qty\":0}]}");
        assertThat(r.errors()).extracting(FieldError::field).containsExactly("items[1].qty");
        assertThat(has(run("{\"name\":\"Ann\",\"agree\":true,\"items\":\"x\"}"), "items", "type")).isTrue();
    }

    @Test
    void flatDataObjectIsAccepted() {
        JsonNode flat = json.readTree("{\"name\":\"Ann\",\"agree\":true}");
        assertThat(validator.validate(json.readTree(SCHEMA), flat).valid()).isTrue();
    }

    @Test
    void nonObjectSubmissionIsRejected() {
        SubmissionValidationResponse r = validator.validate(json.readTree(SCHEMA), json.readTree("[1,2]"));
        assertThat(r.valid()).isFalse();
        assertThat(r.errors()).extracting(FieldError::field).containsExactly("data");
    }

    @Test
    void hiddenWhenShowFalseAndValueMatches() {
        JsonNode schema = json.readTree("""
                {"components":[{"type":"textfield","key":"other","validate":{"required":true},
                  "conditional":{"show":false,"when":"kind","eq":"none"}}]}""");
        assertThat(validator.validate(schema, json.readTree("{\"kind\":\"none\"}")).valid()).isTrue();
        assertThat(validator.validate(schema, json.readTree("{\"kind\":\"x\"}")).valid()).isFalse();
    }
}
