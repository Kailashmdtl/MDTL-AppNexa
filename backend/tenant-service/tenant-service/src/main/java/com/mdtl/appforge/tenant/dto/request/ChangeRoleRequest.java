package com.mdtl.appforge.tenant.dto.request;

import com.mdtl.appforge.tenant.constants.MemberRole;
import jakarta.validation.constraints.NotNull;

public record ChangeRoleRequest(@NotNull MemberRole role) {
}
