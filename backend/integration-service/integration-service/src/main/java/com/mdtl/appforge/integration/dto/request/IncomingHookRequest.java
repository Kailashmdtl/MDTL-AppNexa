package com.mdtl.appforge.integration.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record IncomingHookRequest(
        @NotNull Long applicationId,
        @NotBlank @Size(max = 150) String name) {
}
