package com.mdtl.appforge.runtime.client;

import com.mdtl.appforge.runtime.constants.ApiPaths;
import com.mdtl.appforge.runtime.exception.BusinessRuleException;
import com.mdtl.appforge.runtime.exception.RemoteServiceException;
import com.mdtl.appforge.runtime.exception.ResourceNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.function.Supplier;

/** Shared helpers for client/ classes: forwards Authorization + tenant header and maps remote errors. */
final class ClientSupport {

    private ClientSupport() {
    }

    static void forwardHeaders(HttpHeaders headers, String tenantId) {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            HttpServletRequest req = attrs.getRequest();
            String auth = req.getHeader(HttpHeaders.AUTHORIZATION);
            if (auth != null) {
                headers.set(HttpHeaders.AUTHORIZATION, auth);
            }
        }
        if (tenantId != null) {
            headers.set(ApiPaths.TENANT_HEADER, tenantId);
        }
    }

    static <T> T call(String service, String resource, Object id, Supplier<T> call) {
        try {
            return call.get();
        } catch (HttpClientErrorException.NotFound e) {
            throw new ResourceNotFoundException(resource, id);
        } catch (HttpClientErrorException e) {
            throw new BusinessRuleException(service + " rejected the request: " + e.getStatusText());
        } catch (RestClientException e) {
            throw new RemoteServiceException(service + " is unavailable", e);
        }
    }
}
