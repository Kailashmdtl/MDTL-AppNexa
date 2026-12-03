package com.mdtl.appforge.reporting.exception;

/** Another AppForge service (e.g. datasource-service) failed or is unreachable. Maps to 502. */
public class UpstreamServiceException extends RuntimeException {
    public UpstreamServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
