package com.mdtl.appforge.reporting.mapper;

import com.mdtl.appforge.reporting.exception.InvalidRequestException;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;

/** Reads/writes the JSON text columns (Jackson 3). */
@Component
public class JsonCodec {

    private static final TypeReference<Map<String, Object>> MAP = new TypeReference<>() {
    };

    private final ObjectMapper mapper;

    public JsonCodec() {
        this(JsonMapper.builder().build());
    }

    public JsonCodec(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    public String write(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return mapper.writeValueAsString(value);
        } catch (JacksonException e) {
            throw new InvalidRequestException("Value cannot be stored as JSON: " + e.getOriginalMessage());
        }
    }

    public <T> T read(String json, Class<T> type) {
        if (json == null || json.isBlank()) {
            return null;
        }
        return mapper.readValue(json, type);
    }

    public Map<String, Object> readMap(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        return mapper.readValue(json, MAP);
    }

    /** Any JSON value (object, array, scalar). */
    public Object readAny(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        return mapper.readValue(json, Object.class);
    }
}
