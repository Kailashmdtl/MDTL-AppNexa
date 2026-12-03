package com.mdtl.appforge.designer.exception;

import java.util.Map;

/** A page layout or form schema that is not structurally valid. Mapped to 400 with fieldErrors. */
public class InvalidDesignException extends RuntimeException {

    private final transient Map<String, String> fieldErrors;

    public InvalidDesignException(String message, Map<String, String> fieldErrors) {
        super(message);
        this.fieldErrors = fieldErrors == null ? Map.of() : java.util.Collections.unmodifiableMap(new java.util.LinkedHashMap<>(fieldErrors));
    }

    public Map<String, String> getFieldErrors() {
        return fieldErrors;
    }
}
