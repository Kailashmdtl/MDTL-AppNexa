package com.mdtl.appforge.application.dto.request;

import com.mdtl.appforge.application.constants.ApplicationStatus;
import jakarta.validation.constraints.NotNull;

public record ChangeStatusRequest(@NotNull ApplicationStatus status) {
}
