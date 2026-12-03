package com.mdtl.appforge.runtime.service;

import com.mdtl.appforge.runtime.dto.request.CollectionRequest;
import com.mdtl.appforge.runtime.dto.response.CollectionResponse;

import java.util.List;
import java.util.Optional;

/** CMS collection schemas of an app. */
public interface CollectionService {

    List<CollectionResponse> list(String tenantId, Long appId);

    CollectionResponse get(String tenantId, Long appId, String key);

    /** The schema when one exists (records of collections without a schema are not validated). */
    Optional<CollectionResponse> find(String tenantId, Long appId, String key);

    CollectionResponse create(String tenantId, Long appId, CollectionRequest request);

    CollectionResponse update(String tenantId, Long appId, String key, CollectionRequest request);

    /** Deletes the schema only; records stay in runtime_records. */
    void delete(String tenantId, Long appId, String key);
}
