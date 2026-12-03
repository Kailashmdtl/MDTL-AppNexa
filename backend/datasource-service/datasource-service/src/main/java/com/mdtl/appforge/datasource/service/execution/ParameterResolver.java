package com.mdtl.appforge.datasource.service.execution;

import com.mdtl.appforge.datasource.dto.request.QueryParameter;
import com.mdtl.appforge.datasource.exception.BusinessRuleException;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Resolves a placeholder value: supplied value, else declared default, else null (or error if required/undeclared). */
public final class ParameterResolver {

    private final Map<String, QueryParameter> definitions = new HashMap<>();
    private final Map<String, Object> values;

    public ParameterResolver(List<QueryParameter> definitions, Map<String, Object> values) {
        if (definitions != null) {
            definitions.forEach(d -> this.definitions.put(d.name(), d));
        }
        this.values = values == null ? Map.of() : values;
    }

    public Object resolve(String name) {
        QueryParameter def = definitions.get(name);
        Object v;
        if (values.containsKey(name)) {
            v = values.get(name);
        } else if (def != null) {
            v = def.defaultValue();
        } else {
            throw new BusinessRuleException("Missing value for parameter '" + name + "'");
        }
        if (v == null && def != null && def.required()) {
            throw new BusinessRuleException("Parameter '" + name + "' is required");
        }
        if (v instanceof Collection<?> || v instanceof Map<?, ?> || (v != null && v.getClass().isArray())) {
            throw new BusinessRuleException("Parameter '" + name + "' must be a single value");
        }
        return coerce(name, v, def == null ? null : def.type());
    }

    private static Object coerce(String name, Object v, String type) {
        if (v == null || type == null || !(v instanceof String s)) {
            return v;
        }
        try {
            return switch (type.toLowerCase(Locale.ROOT)) {
                case "number" -> s.isBlank() ? null : new BigDecimal(s.trim());
                case "boolean" -> Boolean.parseBoolean(s.trim());
                default -> s;
            };
        } catch (NumberFormatException e) {
            throw new BusinessRuleException("Parameter '" + name + "' must be a number");
        }
    }
}
