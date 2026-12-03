package com.mdtl.appforge.tenant.dto.request;

import com.mdtl.appforge.tenant.validation.ValidSlug;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Used for create and update. Empty slug on create = generated from the name. */
public record WorkspaceRequest(
        @NotBlank @Size(max = 150) String name,
        @ValidSlug @Size(max = 150) String slug,
        @Size(max = 1000) String description) {
}
