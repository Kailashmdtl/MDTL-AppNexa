package com.mdtl.appforge.template.mapper;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

/** One shared Jackson 3 mapper for JSON columns and generated JSON files. */
public final class JsonSupport {

    public static final JsonMapper MAPPER = JsonMapper.builder().build();

    private JsonSupport() {
    }

    public static String write(Object value) {
        return MAPPER.writeValueAsString(value);
    }

    public static String pretty(Object value) {
        return MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(value);
    }

    public static JsonNode readTree(String json) {
        return MAPPER.readTree(json);
    }

    /** @return the parsed JSON or null if the text is not valid JSON. */
    public static JsonNode tryReadTree(String json) {
        try {
            return MAPPER.readTree(json);
        } catch (JacksonException e) {
            return null;
        }
    }

    public static <T> List<T> readList(String json, Class<T> type) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        return MAPPER.readValue(json, MAPPER.getTypeFactory().constructCollectionType(List.class, type));
    }
}
