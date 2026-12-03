package com.mdtl.appforge.integration.service;

import com.mdtl.appforge.integration.dto.request.IncomingHookRequest;
import com.mdtl.appforge.integration.dto.response.HookReceivedResponse;
import com.mdtl.appforge.integration.dto.response.IncomingEventResponse;
import com.mdtl.appforge.integration.dto.response.IncomingHookResponse;
import com.mdtl.appforge.integration.dto.response.PageResponse;
import org.springframework.data.domain.Pageable;

public interface IncomingHookService {

    /** The response carries the token and public URL; they are not retrievable later. */
    IncomingHookResponse create(String tenantId, IncomingHookRequest request);

    PageResponse<IncomingHookResponse> list(String tenantId, Long applicationId, Pageable pageable);

    IncomingHookResponse setEnabled(String tenantId, Long id, boolean enabled);

    void delete(String tenantId, Long id);

    PageResponse<IncomingEventResponse> events(String tenantId, Long id, Pageable pageable);

    /** Public entry point: stores the payload for the hook identified by the token. */
    HookReceivedResponse receive(String token, String contentType, String payload, String sourceIp);
}
