package com.mdtl.appforge.datasource.exception;

/** The target database / REST API rejected or failed the query. */
public class QueryExecutionException extends RuntimeException {
    public QueryExecutionException(String message, Throwable cause) {
        super(message, cause);
    }
}
