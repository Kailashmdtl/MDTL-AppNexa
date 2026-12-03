package com.mdtl.appforge.runtime.dto.response;

import java.util.List;

/** created = keys created by this call, existing = keys that were already there (left unchanged). */
public record BlogSetupResponse(List<String> created, List<String> existing, List<CollectionResponse> collections) {
}
