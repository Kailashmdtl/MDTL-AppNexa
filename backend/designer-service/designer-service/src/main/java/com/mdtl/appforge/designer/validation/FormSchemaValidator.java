package com.mdtl.appforge.designer.validation;

import com.mdtl.appforge.designer.constants.FormComponentTypes;
import com.mdtl.appforge.designer.exception.InvalidDesignException;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Checks a form schema on save: valid JSON object with a "components" array, known types,
 * input components have a unique key, validate/conditional blocks are well-formed.
 */
@Component
public class FormSchemaValidator {

    private static final Pattern KEY = Pattern.compile("^[A-Za-z_][A-Za-z0-9_]*$");
    private static final int MAX_DEPTH = 20;

    private final JsonMapper jsonMapper;

    public FormSchemaValidator(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    /** Accepts a JSON object or a string holding JSON; returns the validated schema object. */
    public JsonNode validate(JsonNode schema) {
        JsonNode root = schema;
        if (root != null && root.isString()) {
            try {
                root = jsonMapper.readTree(root.asString());
            } catch (JacksonException e) {
                throw new InvalidDesignException("Form schema is not valid JSON", Map.of("schema", "not valid JSON"));
            }
        }
        if (root == null || !root.isObject()) {
            throw new InvalidDesignException("Form schema must be a JSON object", Map.of("schema", "must be an object"));
        }
        JsonNode comps = root.get("components");
        if (comps == null || !comps.isArray()) {
            throw new InvalidDesignException("Form schema needs a components array",
                    Map.of("schema.components", "must be an array"));
        }
        Map<String, String> errors = new LinkedHashMap<>();
        Set<String> keys = new HashSet<>();
        int i = 0;
        for (JsonNode c : comps) {
            check(c, "components[" + (i++) + "]", keys, errors, 1);
        }
        if (!errors.isEmpty()) {
            throw new InvalidDesignException("Form schema is invalid", errors);
        }
        return root;
    }

    private void check(JsonNode c, String path, Set<String> keys, Map<String, String> errors, int depth) {
        if (depth > MAX_DEPTH) {
            errors.putIfAbsent(path, "nesting deeper than " + MAX_DEPTH + " levels");
            return;
        }
        if (c == null || !c.isObject()) {
            errors.putIfAbsent(path, "must be an object");
            return;
        }
        String type = FormSchemas.text(c, "type");
        if (type == null || !FormComponentTypes.ALLOWED.contains(type)) {
            errors.putIfAbsent(path + ".type", "must be one of " + FormComponentTypes.ALL);
        }
        String key = FormSchemas.text(c, "key");
        boolean needsKey = type == null || !FormComponentTypes.NON_INPUT.contains(type);
        if (key == null || key.isBlank()) {
            if (needsKey) {
                errors.putIfAbsent(path + ".key", "is required");
            }
        } else if (!KEY.matcher(key).matches()) {
            errors.putIfAbsent(path + ".key", "must start with a letter or _ and contain only letters, digits, _");
        } else if (!keys.add(key)) {
            errors.putIfAbsent(path + ".key", "duplicate key '" + key + "'");
        }
        checkValidate(c.get("validate"), path + ".validate", errors);
        checkConditional(c.get("conditional"), path + ".conditional", errors);

        // datagrid children live in their own row scope, so their keys only need to be unique inside the grid
        Set<String> childKeys = "datagrid".equals(type) ? new HashSet<>() : keys;
        List<JsonNode> children = FormSchemas.children(c);
        for (int i = 0; i < children.size(); i++) {
            check(children.get(i), path + ".components[" + i + "]", childKeys, errors, depth + 1);
        }
    }

    private void checkValidate(JsonNode v, String path, Map<String, String> errors) {
        if (v == null || v.isNull()) {
            return;
        }
        if (!v.isObject()) {
            errors.putIfAbsent(path, "must be an object");
            return;
        }
        for (String n : List.of("min", "max", "minLength", "maxLength")) {
            JsonNode x = v.get(n);
            if (x != null && !x.isNull() && !(x.isNumber() || isNumericText(x))) {
                errors.putIfAbsent(path + "." + n, "must be a number");
            }
        }
        JsonNode pattern = v.get("pattern");
        if (pattern != null && !pattern.isNull() && !pattern.asString().isEmpty()) {
            try {
                Pattern.compile(pattern.asString());
            } catch (PatternSyntaxException e) {
                errors.putIfAbsent(path + ".pattern", "is not a valid regular expression");
            }
        }
        JsonNode required = v.get("required");
        if (required != null && !required.isNull() && !required.isBoolean()) {
            errors.putIfAbsent(path + ".required", "must be true or false");
        }
    }

    private void checkConditional(JsonNode cond, String path, Map<String, String> errors) {
        if (cond == null || cond.isNull()) {
            return;
        }
        if (!cond.isObject()) {
            errors.putIfAbsent(path, "must be an object");
            return;
        }
        String when = FormSchemas.text(cond, "when");
        JsonNode show = cond.get("show");
        if (when != null && !when.isBlank() && show != null && !show.isNull()
                && !show.isBoolean() && !"true".equals(show.asString()) && !"false".equals(show.asString())) {
            errors.putIfAbsent(path + ".show", "must be true or false");
        }
    }

    private static boolean isNumericText(JsonNode x) {
        if (!x.isString()) {
            return false;
        }
        try {
            Double.parseDouble(x.asString());
            return true;
        } catch (NumberFormatException e) {
            return x.asString().isEmpty();
        }
    }
}
