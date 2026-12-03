package com.mdtl.appforge.designer.dto.request;

import com.mdtl.appforge.designer.validation.ValidSlug;
import jakarta.validation.constraints.*;
import tools.jackson.databind.JsonNode;

/** Every save creates a new page version. Null layout/styles/settings keep the current value. */
public record UpdatePageRequest(
        @NotBlank @Size(max = 150) String name,
        @ValidSlug @Size(max = 150) String slug,
        @Pattern(regexp = "^/[A-Za-z0-9/_:.\\-]*$", message = "must start with / and contain only URL path characters")
        @Size(max = 300) String routePath,
        @Min(0) Integer sortOrder,
        Boolean home,
        JsonNode layout,
        @Size(max = 500000) String styles,
        JsonNode settings,
        @Size(max = 500) String comment,
        JsonNode seo,
        @Pattern(regexp = "^(STATIC|DYNAMIC_ITEM|DYNAMIC_LIST)$", message = "must be STATIC, DYNAMIC_ITEM or DYNAMIC_LIST")
        String pageType,
        @Pattern(regexp = "^[A-Za-z][A-Za-z0-9_-]{0,99}$", message = "must be a collection key") String collectionKey,
        @Pattern(regexp = "^/[A-Za-z0-9/_:.{}-]*$", message = "must start with / and contain only URL path characters or {field}")
        @Size(max = 300) String urlPattern) {
}
