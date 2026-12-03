package com.mdtl.appforge.datasource.exception;

/** APPFORGE_ENCRYPTION_KEY is missing or invalid, so secrets cannot be stored or read. */
public class EncryptionNotConfiguredException extends RuntimeException {
    public EncryptionNotConfiguredException(String message) {
        super(message);
    }
}
