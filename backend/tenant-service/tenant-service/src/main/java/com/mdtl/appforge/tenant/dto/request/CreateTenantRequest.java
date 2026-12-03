package com.mdtl.appforge.tenant.dto.request;

import com.mdtl.appforge.tenant.validation.ValidSlug;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateTenantRequest(
        @ValidSlug @Size(max = 64) String code,
        @NotBlank @Size(max = 150) String name,
        @Size(max = 50) String plan,
        @Size(max = 20) String defaultLocale,
        @Size(max = 64) String timezone,
        @Size(max = 500) String logoUrl,
        @Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "must be a hex colour like #1E88E5") String primaryColor) {
}
