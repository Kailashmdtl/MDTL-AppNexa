package com.mdtl.appforge.workflow.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** A rejection always needs a reason. */
public record RejectRequest(@NotBlank @Size(max = 2000) String comment) {
}
