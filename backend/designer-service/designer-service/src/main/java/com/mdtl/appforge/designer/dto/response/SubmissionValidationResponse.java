package com.mdtl.appforge.designer.dto.response;

import java.util.List;

/**
 * Result of validating a submission against a form schema.
 * field = component key (datagrid rows: "grid[0].qty"), rule = required|min|max|minLength|maxLength|pattern|type|values.
 */
public record SubmissionValidationResponse(boolean valid, List<FieldError> errors) {

    public record FieldError(String field, String rule, String message) {
    }
}
