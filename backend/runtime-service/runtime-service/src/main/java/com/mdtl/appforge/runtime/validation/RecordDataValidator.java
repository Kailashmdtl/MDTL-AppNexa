package com.mdtl.appforge.runtime.validation;

import com.mdtl.appforge.runtime.dto.request.CollectionRequest;
import com.mdtl.appforge.runtime.dto.response.CollectionResponse.FieldDef;
import com.mdtl.appforge.runtime.exception.RecordValidationException;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Checks record data against CMS collection fields (types and required) and checks collection schemas.
 * Data keys that are not declared fields are allowed (stored as is).
 */
public final class RecordDataValidator {

    private static final Pattern HTTP_URL = Pattern.compile("(?i)^https?://\\S+$");
    private static final Pattern RELATIVE_URL = Pattern.compile("^/[^/\\s]\\S*$|^/$");

    private RecordDataValidator() {
    }

    /** @return field errors ({field: message}); empty when the data is valid. */
    public static Map<String, String> validate(List<FieldDef> fields, Map<String, Object> data) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (FieldDef f : fields) {
            Object v = data.get(f.key());
            if (isEmpty(v)) {
                if (f.required()) {
                    errors.put(f.key(), "is required");
                }
                continue;
            }
            String problem = checkType(f.type(), v);
            if (problem != null) {
                errors.put(f.key(), problem);
            }
        }
        return errors;
    }

    public static void require(List<FieldDef> fields, Map<String, Object> data) {
        Map<String, String> errors = validate(fields, data);
        if (!errors.isEmpty()) {
            throw new RecordValidationException("Record does not match the collection fields", errors);
        }
    }

    /** Field keys unique; slugField must name a TEXT field. */
    public static void requireValidSchema(CollectionRequest r) {
        Map<String, String> errors = new LinkedHashMap<>();
        Set<String> keys = new HashSet<>();
        for (int i = 0; i < r.fields().size(); i++) {
            if (!keys.add(r.fields().get(i).key())) {
                errors.put("fields[" + i + "].key", "duplicate key '" + r.fields().get(i).key() + "'");
            }
        }
        if (r.slugField() != null && !r.slugField().isBlank()) {
            boolean ok = r.fields().stream().anyMatch(f -> f.key().equals(r.slugField())
                    && f.type() == com.mdtl.appforge.runtime.constants.CmsEnums.FieldType.TEXT);
            if (!ok) {
                errors.put("slugField", "must be the key of a TEXT field");
            }
        }
        if (!errors.isEmpty()) {
            throw new RecordValidationException("Collection schema is invalid", errors);
        }
    }

    static boolean isEmpty(Object v) {
        return v == null || (v instanceof String s && s.isBlank()) || (v instanceof Collection<?> c && c.isEmpty());
    }

    private static String checkType(String type, Object v) {
        return switch (type) {
            case "TEXT", "RICH_TEXT" -> v instanceof String ? null : "must be text";
            case "NUMBER" -> v instanceof Number ? null : "must be a number";
            case "BOOLEAN" -> v instanceof Boolean ? null : "must be true or false";
            case "DATE" -> v instanceof String s && isDate(s) ? null : "must be an ISO date (yyyy-MM-dd or date-time)";
            case "URL" -> v instanceof String s && HTTP_URL.matcher(s).matches() ? null : "must be an http(s) URL";
            case "IMAGE" -> v instanceof String s && (HTTP_URL.matcher(s).matches() || RELATIVE_URL.matcher(s).matches()
                    || s.startsWith("data:image/")) ? null : "must be an image URL";
            case "REFERENCE" -> v instanceof String || v instanceof Number ? null : "must be a record id";
            case "TAGS" -> v instanceof List<?> l && l.stream().allMatch(x -> x instanceof String)
                    ? null : "must be a list of text tags";
            default -> null;
        };
    }

    private static boolean isDate(String s) {
        try {
            LocalDate.parse(s);
            return true;
        } catch (DateTimeParseException e) {
            try {
                OffsetDateTime.parse(s);
                return true;
            } catch (DateTimeParseException e2) {
                return false;
            }
        }
    }
}
