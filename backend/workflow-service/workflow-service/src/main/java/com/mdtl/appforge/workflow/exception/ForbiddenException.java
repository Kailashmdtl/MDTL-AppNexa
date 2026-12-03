package com.mdtl.appforge.workflow.exception;

/** The caller is authenticated but not allowed to act on this resource (e.g. not the current approver). */
public class ForbiddenException extends RuntimeException {
    public ForbiddenException(String message) {
        super(message);
    }
}
