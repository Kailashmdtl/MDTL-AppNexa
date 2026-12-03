package com.mdtl.appforge.tenant.dto.request;

import com.mdtl.appforge.tenant.constants.MemberRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AddMemberRequest(@NotBlank @Size(max = 64) String userId, @NotNull MemberRole role) {
}
