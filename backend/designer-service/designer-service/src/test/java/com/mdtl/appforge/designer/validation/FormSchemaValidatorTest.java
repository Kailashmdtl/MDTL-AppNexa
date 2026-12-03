package com.mdtl.appforge.designer.validation;

import com.mdtl.appforge.designer.exception.InvalidDesignException;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

class FormSchemaValidatorTest {

    private final JsonMapper json = JsonMapper.builder().build();
    private final FormSchemaValidator validator = new FormSchemaValidator(json);

    @Test
    void acceptsNestedLayoutComponents() {
        JsonNode schema = json.readTree("""
                {"components":[
                  {"type":"panel","components":[{"type":"textfield","key":"a"}]},
                  {"type":"columns","columns":[{"components":[{"type":"email","key":"b"}]},
                                               {"components":[{"type":"number","key":"c","validate":{"min":1}}]}]},
                  {"type":"datagrid","key":"rows","components":[{"type":"textfield","key":"a"}]},
                  {"type":"button","label":"Save"}
                ]}""");
        assertThat(validator.validate(schema)).isSameAs(schema);
    }

    @Test
    void parsesSchemaGivenAsJsonString() {
        JsonNode text = json.getNodeFactory().stringNode("{\"components\":[{\"type\":\"textfield\",\"key\":\"x\"}]}");
        assertThat(validator.validate(text).get("components").size()).isEqualTo(1);
    }

    @Test
    void rejectsInvalidJsonString() {
        JsonNode text = json.getNodeFactory().stringNode("{not json");
        assertThatThrownBy(() -> validator.validate(text)).isInstanceOf(InvalidDesignException.class)
                .hasMessageContaining("not valid JSON");
    }

    @Test
    void rejectsMissingComponents() {
        assertThatThrownBy(() -> validator.validate(json.readTree("{}")))
                .isInstanceOf(InvalidDesignException.class);
    }

    @Test
    void reportsDuplicateKeysUnknownTypesAndBadRules() {
        JsonNode schema = json.readTree("""
                {"components":[
                  {"type":"textfield","key":"a"},
                  {"type":"panel","components":[{"type":"textfield","key":"a"}]},
                  {"type":"slider","key":"s"},
                  {"type":"number"},
                  {"type":"textfield","key":"p","validate":{"pattern":"([a-z","min":"abc"}},
                  {"type":"textfield","key":"9bad"}
                ]}""");
        InvalidDesignException ex = catchThrowableOfType(InvalidDesignException.class,
                () -> validator.validate(schema));
        assertThat(ex.getFieldErrors()).containsKeys(
                "components[1].components[0].key", "components[2].type", "components[3].key",
                "components[4].validate.pattern", "components[4].validate.min", "components[5].key");
    }
}
