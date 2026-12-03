package com.mdtl.appforge.workflow.validation;

import com.mdtl.appforge.workflow.expression.ExpressionEvaluator;
import com.mdtl.appforge.workflow.expression.ExpressionException;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class ExpressionSyntaxValidator implements ConstraintValidator<ValidExpression, String> {

    private static final ExpressionEvaluator EVALUATOR = new ExpressionEvaluator();

    @Override
    public boolean isValid(String value, ConstraintValidatorContext ctx) {
        try {
            EVALUATOR.validate(value);
            return true;
        } catch (ExpressionException e) {
            // Strip message-interpolation characters so user input can never be evaluated as an EL template.
            String safe = e.getMessage().replaceAll("[{}$#\\\\]", "");
            ctx.disableDefaultConstraintViolation();
            ctx.buildConstraintViolationWithTemplate("is not a valid expression: " + safe).addConstraintViolation();
            return false;
        }
    }
}
