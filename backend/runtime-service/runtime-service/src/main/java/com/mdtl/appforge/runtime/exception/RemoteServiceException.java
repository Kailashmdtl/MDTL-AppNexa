package com.mdtl.appforge.runtime.exception;

/** Another AppForge service could not be reached or failed; returned as 503. */
public class RemoteServiceException extends RuntimeException {
    public RemoteServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
