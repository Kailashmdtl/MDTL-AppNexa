package com.mdtl.appforge.identity.dto.request;

import jakarta.validation.constraints.NotNull;

public record ChangeEnabledRequest(@NotNull Boolean enabled) {
}
