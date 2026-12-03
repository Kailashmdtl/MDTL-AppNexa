package com.mdtl.appforge.designer.service.impl;

import com.mdtl.appforge.designer.client.ApplicationServiceClient;
import com.mdtl.appforge.designer.exception.BusinessRuleException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Optionally checks with application-service that an application exists (off by default). */
@Component
public class ApplicationGuard {

    private final ApplicationServiceClient client;
    private final boolean enabled;

    public ApplicationGuard(ApplicationServiceClient client,
                            @Value("${appforge.services.application.validate-application:false}") boolean enabled) {
        this.client = client;
        this.enabled = enabled;
    }

    public void check(String tenantId, Long applicationId) {
        if (enabled && !client.applicationExists(tenantId, applicationId)) {
            throw new BusinessRuleException("Application does not exist: " + applicationId);
        }
    }
}
