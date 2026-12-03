package com.mdtl.appforge.template.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** JDL-like text; see README for the supported subset. */
public record ImportJdlRequest(
        @NotNull Long applicationId,
        @NotBlank @Size(max = 200_000) String jdl) {
}
