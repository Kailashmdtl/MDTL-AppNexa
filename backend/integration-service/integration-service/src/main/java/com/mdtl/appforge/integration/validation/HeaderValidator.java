package com.mdtl.appforge.integration.validation;

import com.mdtl.appforge.integration.exception.BusinessRuleException;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/** Validates user supplied HTTP headers: token names, no CR/LF, no transport or X-AppForge-* headers. */
public final class HeaderValidator {

    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9-]{1,100}");
    private static final Set<String> RESERVED = Set.of("host", "content-length", "content-type",
            "transfer-encoding", "connection", "upgrade", "te", "trailer", "expect");

    private HeaderValidator() {
    }

    public static Map<String, String> validate(Map<String, String> headers) {
        Map<String, String> clean = new LinkedHashMap<>();
        if (headers == null) {
            return clean;
        }
        headers.forEach((name, value) -> {
            if (name == null || !NAME.matcher(name).matches()) {
                throw new BusinessRuleException("Invalid header name: " + name);
            }
            String lower = name.toLowerCase(Locale.ROOT);
            if (RESERVED.contains(lower) || lower.startsWith("x-appforge-")) {
                throw new BusinessRuleException("Header cannot be overridden: " + name);
            }
            if (value == null || value.length() > 1000 || value.indexOf('\r') >= 0 || value.indexOf('\n') >= 0) {
                throw new BusinessRuleException("Invalid value for header " + name);
            }
            clean.put(name, value);
        });
        return clean;
    }
}
