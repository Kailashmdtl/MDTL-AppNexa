package com.mdtl.appforge.runtime.dto.response;

import java.time.Instant;
import java.util.Map;

/** A CMS item as served to public sites (no audit user ids). */
public record PublicItemResponse(Long id, Map<String, Object> data, Instant createdAt, Instant updatedAt) {
}
