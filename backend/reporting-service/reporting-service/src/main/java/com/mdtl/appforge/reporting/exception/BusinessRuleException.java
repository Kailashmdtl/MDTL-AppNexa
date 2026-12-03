package com.mdtl.appforge.reporting.exception;

/** A well-formed request that is not allowed in the current state (e.g. an invalid status change). */
public class BusinessRuleException extends RuntimeException {
    public BusinessRuleException(String message) {
        super(message);
    }
}
