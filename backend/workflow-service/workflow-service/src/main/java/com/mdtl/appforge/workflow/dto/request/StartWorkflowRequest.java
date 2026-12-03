package com.mdtl.appforge.workflow.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Map;

public record StartWorkflowRequest(
        @NotNull Long definitionId,
        @NotBlank @Size(max = 200) String recordRef,
        Map<String, Object> data) {
}
