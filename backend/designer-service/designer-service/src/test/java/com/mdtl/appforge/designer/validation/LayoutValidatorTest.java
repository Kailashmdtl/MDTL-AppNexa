package com.mdtl.appforge.designer.validation;

import com.mdtl.appforge.designer.exception.InvalidDesignException;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

class LayoutValidatorTest {

    private final JsonMapper json = JsonMapper.builder().build();
    private final LayoutValidator validator = new LayoutValidator();

    @Test
    void acceptsValidTree() {
        assertThatCode(() -> validator.validate(json.readTree("""
                {"id":"root","type":"container","props":{},"styles":{},"events":{},
                 "children":[{"id":"h1","type":"heading","props":{"text":"Hi"}}]}""")))
                .doesNotThrowAnyException();
    }

    @Test
    void reportsStructuralErrors() {
        InvalidDesignException ex = catchThrowableOfType(InvalidDesignException.class, () -> validator.validate(
                json.readTree("""
                        {"id":"root","type":"container","children":[
                          {"id":"root","type":"text"},{"props":[]},5]}""")));
        assertThat(ex.getFieldErrors()).containsKeys("layout.children[0].id", "layout.children[1].type",
                "layout.children[1].props", "layout.children[2]");
    }
}
