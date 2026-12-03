package com.mdtl.appforge.runtime.exception;

import java.util.Map;

/** Business rules (workflow-service) rejected the record; returned as 422 with one entry per error. */
public class RuleValidationException extends RuntimeException {

    private final transient Map<String, String> errors;

    public RuleValidationException(Map<String, String> errors) {
        super("Business rule validation failed");
        this.errors = errors;
    }

    public Map<String, String> getErrors() {
        return errors;
    }
}
