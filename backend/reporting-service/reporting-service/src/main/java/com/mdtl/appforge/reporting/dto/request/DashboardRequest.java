package com.mdtl.appforge.reporting.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Create / update (full replace) a dashboard. */
public record DashboardRequest(
        @NotNull Long applicationId,
        @NotBlank @Size(max = 150) String name,
        @Size(max = 1000) String description,
        @Valid DashboardLayout layout) {
}
