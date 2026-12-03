package com.mdtl.appforge.designer.dto.request;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import tools.jackson.databind.JsonNode;

/**
 * Site settings update. Every field is optional: null keeps the current value.
 * An empty string for faviconUrl, logoUrl or customDomain clears it.
 */
public record SiteRequest(
        @Size(max = 150) String siteName,
        JsonNode theme,
        JsonNode header,
        JsonNode footer,
        JsonNode menus,
        @Size(max = 1000) String faviconUrl,
        @Size(max = 1000) String logoUrl,
        JsonNode seoDefaults,
        @Size(max = 255)
        @Pattern(regexp = "^$|^(?=.{1,255}$)([A-Za-z0-9]([A-Za-z0-9-]{0,61}[A-Za-z0-9])?[.])+[A-Za-z]{2,63}$",
                message = "must be a host name such as www.example.com")
        String customDomain) {
}
