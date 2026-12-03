package com.mdtl.appforge.template.exception;

import java.util.List;

/** An entity model (or JDL text) that breaks naming / type rules. Mapped to 400 with one entry per problem. */
public class InvalidModelException extends RuntimeException {

    private final List<String> errors;

    public InvalidModelException(List<String> errors) {
        super("Invalid entity model: " + String.join("; ", errors));
        this.errors = List.copyOf(errors);
    }

    public InvalidModelException(String error) {
        this(List.of(error));
    }

    public List<String> getErrors() {
        return errors;
    }
}
