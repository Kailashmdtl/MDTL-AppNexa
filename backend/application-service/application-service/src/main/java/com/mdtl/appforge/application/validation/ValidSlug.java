package com.mdtl.appforge.application.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

/** Lower-case letters, digits and single hyphens, e.g. "leave-request-app". Null is allowed (slug is generated). */
@Documented
@Constraint(validatedBy = SlugValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidSlug {
    String message() default "must contain only lower-case letters, digits and single hyphens";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
