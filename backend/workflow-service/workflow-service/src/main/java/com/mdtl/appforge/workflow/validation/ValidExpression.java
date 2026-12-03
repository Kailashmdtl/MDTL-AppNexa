package com.mdtl.appforge.workflow.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** The value must be blank or a syntactically valid rule expression. */
@Target({ElementType.FIELD, ElementType.RECORD_COMPONENT, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = ExpressionSyntaxValidator.class)
public @interface ValidExpression {
    String message() default "is not a valid expression";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
