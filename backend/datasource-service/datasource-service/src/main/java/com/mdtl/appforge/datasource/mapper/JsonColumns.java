package com.mdtl.appforge.datasource.mapper;

import com.mdtl.appforge.datasource.dto.request.QueryParameter;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;

/** Converts small JSON text columns (headers, parameter definitions) to and from objects. */
public final class JsonColumns {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final TypeReference<Map<String, String>> HEADERS = new TypeReference<>() {
    };
    private static final TypeReference<List<QueryParameter>> PARAMS = new TypeReference<>() {
    };

    private JsonColumns() {
    }

    public static String write(Object value) {
        if (value == null || (value instanceof Map<?, ?> m && m.isEmpty())
                || (value instanceof List<?> l && l.isEmpty())) {
            return null;
        }
        return JSON.writeValueAsString(value);
    }

    public static Map<String, String> headers(String json) {
        return json == null || json.isBlank() ? Map.of() : JSON.readValue(json, HEADERS);
    }

    public static List<QueryParameter> parameters(String json) {
        return json == null || json.isBlank() ? List.of() : JSON.readValue(json, PARAMS);
    }
}
