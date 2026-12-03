package com.mdtl.appforge.runtime.exception;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Record data (or a collection schema) is invalid. Mapped to 422 with fieldErrors. */
public class RecordValidationException extends RuntimeException {

    private final transient Map<String, String> errors;

    public RecordValidationException(String message, Map<String, String> errors) {
        super(message);
        this.errors = Collections.unmodifiableMap(new LinkedHashMap<>(errors));
    }

    public Map<String, String> getErrors() {
        return errors;
    }
}
