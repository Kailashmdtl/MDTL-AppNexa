package com.mdtl.appforge.designer.validation;

import com.mdtl.appforge.designer.constants.FormComponentTypes;
import com.mdtl.appforge.designer.dto.response.SubmissionValidationResponse;
import com.mdtl.appforge.designer.dto.response.SubmissionValidationResponse.FieldError;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Server-side validation of a submission against a (already schema-validated) form.
 * Submission may be {"data": {...}} (Form.io style) or the data object itself.
 * Supported rules: required, min, max (number), minLength, maxLength, pattern (full match), type checks
 * for number/email/datetime, allowed values for select/radio, datagrid rows, conditional show/when/eq.
 * validate.custom (JS expressions) is evaluated only in the browser and ignored here.
 */
@Component
public class SubmissionValidator {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    public SubmissionValidationResponse validate(JsonNode schema, JsonNode submission) {
        JsonNode data = submission;
        if (data != null && data.has("data") && data.get("data").isObject()) {
            data = data.get("data");
        }
        List<FieldError> errors = new ArrayList<>();
        if (data == null || !data.isObject()) {
            errors.add(new FieldError("data", "type", "Submission data must be a JSON object"));
            return new SubmissionValidationResponse(false, errors);
        }
        JsonNode comps = schema == null ? null : schema.get("components");
        if (comps != null && comps.isArray()) {
            for (JsonNode c : comps) {
                validateComponent(c, data, "", errors);
            }
        }
        return new SubmissionValidationResponse(errors.isEmpty(), errors);
    }

    private void validateComponent(JsonNode c, JsonNode data, String prefix, List<FieldError> errors) {
        if (c == null || !c.isObject() || !isVisible(c, data)) {
            return;
        }
        String type = Objects.requireNonNullElse(FormSchemas.text(c, "type"), "");
        if (FormComponentTypes.LAYOUT.contains(type)) {
            for (JsonNode child : FormSchemas.children(c)) {
                validateComponent(child, data, prefix, errors);
            }
            return;
        }
        if (FormComponentTypes.NON_INPUT.contains(type)) {
            return;
        }
        String key = FormSchemas.text(c, "key");
        if (key == null) {
            return;
        }
        String field = prefix + key;
        String label = Objects.requireNonNullElse(FormSchemas.text(c, "label"), key);
        JsonNode v = c.path("validate");
        JsonNode value = data.get(key);

        if (isEmpty(type, value)) {
            if (v.path("required").asBoolean(false)) {
                errors.add(error(v, field, "required", label + " is required"));
            }
            return;
        }
        if ("datagrid".equals(type)) {
            validateGrid(c, value, field, label, v, errors);
            return;
        }
        if (value.isArray() && ("select".equals(type) || "file".equals(type))) {
            if ("select".equals(type)) {
                for (JsonNode item : value) {
                    checkAllowedValue(c, item, field, label, v, errors);
                }
            }
            return;
        }
        if (!checkType(type, value, field, label, v, errors)) {
            return;
        }
        checkNumberRange(type, value, field, label, v, errors);
        checkLength(value, field, label, v, errors);
        checkPattern(value, field, label, v, errors);
        if ("select".equals(type) || "radio".equals(type)) {
            checkAllowedValue(c, value, field, label, v, errors);
        }
    }

    private void validateGrid(JsonNode c, JsonNode value, String field, String label, JsonNode v,
                              List<FieldError> errors) {
        if (!value.isArray()) {
            errors.add(error(v, field, "type", label + " must be a list of rows"));
            return;
        }
        Integer minRows = intOrNull(v.get("minLength"));
        Integer maxRows = intOrNull(v.get("maxLength"));
        if (minRows != null && value.size() < minRows) {
            errors.add(error(v, field, "minLength", label + " needs at least " + minRows + " rows"));
        }
        if (maxRows != null && value.size() > maxRows) {
            errors.add(error(v, field, "maxLength", label + " allows at most " + maxRows + " rows"));
        }
        for (int i = 0; i < value.size(); i++) {
            JsonNode row = value.get(i);
            String rowPrefix = field + "[" + i + "].";
            if (!row.isObject()) {
                errors.add(new FieldError(field + "[" + i + "]", "type", label + " row must be an object"));
                continue;
            }
            for (JsonNode child : FormSchemas.children(c)) {
                validateComponent(child, row, rowPrefix, errors);
            }
        }
    }

    private boolean checkType(String type, JsonNode value, String field, String label, JsonNode v,
                              List<FieldError> errors) {
        switch (type) {
            case "number" -> {
                if (toNumber(value) == null) {
                    errors.add(error(v, field, "type", label + " must be a number"));
                    return false;
                }
            }
            case "email" -> {
                if (!value.isString() || !EMAIL.matcher(value.asString()).matches()) {
                    errors.add(error(v, field, "type", label + " must be a valid email address"));
                    return false;
                }
            }
            case "datetime" -> {
                if (!value.isString() || !isDate(value.asString())) {
                    errors.add(error(v, field, "type", label + " must be an ISO date or date-time"));
                    return false;
                }
            }
            case "checkbox" -> {
                if (!value.isBoolean()) {
                    errors.add(error(v, field, "type", label + " must be true or false"));
                    return false;
                }
            }
            default -> {
                // text-like values: anything scalar is accepted
                if (value.isObject() && !"file".equals(type)) {
                    errors.add(error(v, field, "type", label + " must be a single value"));
                    return false;
                }
            }
        }
        return true;
    }

    private void checkNumberRange(String type, JsonNode value, String field, String label, JsonNode v,
                                  List<FieldError> errors) {
        if (!"number".equals(type)) {
            return;
        }
        BigDecimal n = toNumber(value);
        BigDecimal min = toNumber(v.get("min"));
        BigDecimal max = toNumber(v.get("max"));
        if (min != null && n.compareTo(min) < 0) {
            errors.add(error(v, field, "min", label + " must be at least " + min.stripTrailingZeros().toPlainString()));
        }
        if (max != null && n.compareTo(max) > 0) {
            errors.add(error(v, field, "max", label + " must be at most " + max.stripTrailingZeros().toPlainString()));
        }
    }

    private void checkLength(JsonNode value, String field, String label, JsonNode v, List<FieldError> errors) {
        if (!value.isString()) {
            return;
        }
        int len = value.asString().codePointCount(0, value.asString().length());
        Integer min = intOrNull(v.get("minLength"));
        Integer max = intOrNull(v.get("maxLength"));
        if (min != null && len < min) {
            errors.add(error(v, field, "minLength", label + " must be at least " + min + " characters"));
        }
        if (max != null && len > max) {
            errors.add(error(v, field, "maxLength", label + " must be at most " + max + " characters"));
        }
    }

    private void checkPattern(JsonNode value, String field, String label, JsonNode v, List<FieldError> errors) {
        String pattern = FormSchemas.text(v, "pattern");
        if (pattern == null || pattern.isEmpty() || !value.isValueNode()) {
            return;
        }
        try {
            if (!Pattern.compile(pattern).matcher(value.asString()).matches()) {
                errors.add(error(v, field, "pattern", label + " has an invalid format"));
            }
        } catch (PatternSyntaxException e) {
            errors.add(new FieldError(field, "pattern", label + " has an invalid validation pattern"));
        }
    }

    /** Allowed values come from "values" (radio, Form.io select) or "data.values" (select). */
    private void checkAllowedValue(JsonNode c, JsonNode value, String field, String label, JsonNode v,
                                   List<FieldError> errors) {
        JsonNode values = c.get("values");
        if (values == null || !values.isArray()) {
            values = c.path("data").get("values");
        }
        if (values == null || !values.isArray() || values.isEmpty()) {
            return;
        }
        String actual = value.asString();
        for (JsonNode opt : values) {
            String allowed = opt.isObject() ? FormSchemas.text(opt, "value") : opt.asString();
            if (actual.equals(allowed)) {
                return;
            }
        }
        errors.add(error(v, field, "values", label + " has a value that is not one of the options"));
    }

    /** conditional {show, when, eq}: when data[when] == eq the component is shown if show, else hidden. */
    static boolean isVisible(JsonNode c, JsonNode data) {
        JsonNode cond = c.get("conditional");
        if (cond == null || !cond.isObject()) {
            return true;
        }
        String when = FormSchemas.text(cond, "when");
        if (when == null || when.isBlank()) {
            return true;
        }
        JsonNode showNode = cond.get("show");
        boolean show = showNode == null || showNode.isNull()
                || showNode.asBoolean(false) || "true".equals(showNode.asString());
        JsonNode actual = data.get(when);
        String actualText = actual == null || actual.isNull() ? "" : actual.asString();
        String eq = Objects.requireNonNullElse(FormSchemas.text(cond, "eq"), "");
        return actualText.equals(eq) == show;
    }

    private static boolean isEmpty(String type, JsonNode value) {
        if (value == null || value.isNull() || value.isMissingNode()) {
            return true;
        }
        if (value.isString()) {
            return value.asString().trim().isEmpty();
        }
        if (value.isArray() || value.isObject()) {
            return value.isEmpty();
        }
        return "checkbox".equals(type) && value.isBoolean() && !value.asBoolean();
    }

    private static BigDecimal toNumber(JsonNode n) {
        if (n == null || n.isNull()) {
            return null;
        }
        if (n.isNumber()) {
            return n.decimalValue();
        }
        if (n.isString() && !n.asString().isBlank()) {
            try {
                return new BigDecimal(n.asString().trim());
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }

    private static Integer intOrNull(JsonNode n) {
        BigDecimal d = toNumber(n);
        return d == null ? null : d.intValue();
    }

    private static boolean isDate(String s) {
        try {
            OffsetDateTime.parse(s);
            return true;
        } catch (DateTimeParseException ignored) {
            // try the next format
        }
        try {
            LocalDateTime.parse(s);
            return true;
        } catch (DateTimeParseException ignored) {
            // try the next format
        }
        try {
            LocalDate.parse(s);
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }

    private static FieldError error(JsonNode v, String field, String rule, String defaultMessage) {
        String custom = FormSchemas.text(v, "customMessage");
        return new FieldError(field, rule, custom == null || custom.isBlank() ? defaultMessage : custom);
    }
}
