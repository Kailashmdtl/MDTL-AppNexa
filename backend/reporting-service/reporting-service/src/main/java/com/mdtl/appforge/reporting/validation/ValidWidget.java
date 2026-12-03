package com.mdtl.appforge.reporting.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

/** A widget needs exactly one data source (reportId or queryId); charts need a labelField and a value field. */
@Documented
@Constraint(validatedBy = WidgetValidator.class)
@Target({ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidWidget {
    String message() default "invalid widget configuration";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
