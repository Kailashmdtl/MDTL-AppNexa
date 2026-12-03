package com.mdtl.appforge.commerce.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Missing slug is derived from the name. parentId must be another category of the same app. */
public record CategoryRequest(
        @NotBlank @Size(max = 150) String name,
        @Size(max = 150) @Pattern(regexp = "^[a-z0-9]+(?:-[a-z0-9]+)*$",
                message = "lower-case letters, digits and single dashes") String slug,
        Long parentId) {
}
