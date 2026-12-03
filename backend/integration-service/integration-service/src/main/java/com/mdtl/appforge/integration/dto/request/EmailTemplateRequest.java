package com.mdtl.appforge.integration.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EmailTemplateRequest(
        Long applicationId,
        @NotBlank @Size(max = 150) String name,
        @NotBlank @Size(max = 500) String subject,
        @NotBlank @Size(max = 100000) String body) {
}
