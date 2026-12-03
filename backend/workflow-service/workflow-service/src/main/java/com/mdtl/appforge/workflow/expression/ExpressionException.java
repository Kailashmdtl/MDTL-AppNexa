package com.mdtl.appforge.workflow.expression;

/** Thrown when an expression cannot be parsed or evaluated. The message is safe to show to designers. */
public class ExpressionException extends RuntimeException {
    public ExpressionException(String message) {
        super(message);
    }
}
