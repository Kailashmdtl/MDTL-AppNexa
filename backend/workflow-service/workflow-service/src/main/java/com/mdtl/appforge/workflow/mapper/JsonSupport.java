package com.mdtl.appforge.workflow.mapper;

import com.mdtl.appforge.workflow.dto.request.RuleActionDto;
import com.mdtl.appforge.workflow.dto.request.WorkflowStepDto;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** (De)serialises the JSON columns (actions, steps, instance data). Jackson 3. */
public final class JsonSupport {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final TypeReference<List<RuleActionDto>> ACTIONS = new TypeReference<>() {
    };
    private static final TypeReference<List<WorkflowStepDto>> STEPS = new TypeReference<>() {
    };
    private static final TypeReference<LinkedHashMap<String, Object>> MAP = new TypeReference<>() {
    };

    private JsonSupport() {
    }

    public static String write(Object value) {
        try {
            return JSON.writeValueAsString(value);
        } catch (JacksonException e) {
            throw new IllegalArgumentException("Value cannot be stored as JSON", e);
        }
    }

    public static List<RuleActionDto> actions(String json) {
        return json == null || json.isBlank() ? List.of() : read(json, ACTIONS);
    }

    public static List<WorkflowStepDto> steps(String json) {
        return json == null || json.isBlank() ? List.of() : read(json, STEPS);
    }

    public static Map<String, Object> map(String json) {
        return json == null || json.isBlank() ? new LinkedHashMap<>() : read(json, MAP);
    }

    /** Deep copy through JSON so callers can mutate freely. */
    public static Map<String, Object> copy(Map<String, Object> data) {
        return data == null ? new LinkedHashMap<>() : map(write(data));
    }

    private static <T> T read(String json, TypeReference<T> type) {
        try {
            return JSON.readValue(json, type);
        } catch (JacksonException e) {
            throw new IllegalStateException("Stored JSON is corrupt", e);
        }
    }
}
