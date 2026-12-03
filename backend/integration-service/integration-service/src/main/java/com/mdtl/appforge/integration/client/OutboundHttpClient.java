package com.mdtl.appforge.integration.client;

import java.net.URI;
import java.util.Map;

/** The one place this service makes HTTP calls to external systems (mocked in tests). */
public interface OutboundHttpClient {

    record HttpResult(int status, String body, String contentType) {
    }

    /**
     * Executes the request and returns the response whatever its status code.
     * Throws a RuntimeException on connection / timeout errors. Redirects are never followed.
     */
    HttpResult exchange(String method, URI uri, Map<String, String> headers, String body);
}
