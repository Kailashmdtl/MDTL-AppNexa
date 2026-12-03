package com.mdtl.appforge.application.dto.request;

import com.mdtl.appforge.application.constants.CollaboratorRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AddCollaboratorRequest(
        @NotBlank @Size(max = 64) String userId,
        @Size(max = 150) String displayName,
        @NotNull CollaboratorRole role) {
}
