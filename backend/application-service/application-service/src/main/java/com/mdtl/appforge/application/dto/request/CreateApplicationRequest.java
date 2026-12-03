package com.mdtl.appforge.application.dto.request;

import com.mdtl.appforge.application.constants.AppEnvironment;
import com.mdtl.appforge.application.validation.ValidSlug;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** New fields (category .. template) are optional; defaults: category "Custom", environment DEVELOPMENT, folder "My applications". */
public record CreateApplicationRequest(
        @NotBlank @Size(max = 150) String name,
        @ValidSlug @Size(max = 150) String slug,
        @Size(max = 1000) String description,
        @Size(max = 100) String icon,
        @Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "must be a hex colour like #1E88E5") String themeColor,
        @Size(max = 64) String ownerId,
        @Size(max = 50) String category,
        @Size(max = 200) String targetUsers,
        AppEnvironment environment,
        @Size(max = 100) String folder,
        @Size(max = 150) String brand,
        String requirements,
        @Size(max = 100) String template) {
}
