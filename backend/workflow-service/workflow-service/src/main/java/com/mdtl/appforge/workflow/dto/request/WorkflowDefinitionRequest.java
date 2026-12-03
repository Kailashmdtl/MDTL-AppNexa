package com.mdtl.appforge.workflow.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record WorkflowDefinitionRequest(
        @NotNull Long applicationId,
        @NotBlank @Size(max = 150) String name,
        @Size(max = 1000) String description,
        @Size(max = 150) String key,
        @NotEmpty @Size(max = 50) List<@Valid @NotNull WorkflowStepDto> steps,
        Boolean active) {
}
