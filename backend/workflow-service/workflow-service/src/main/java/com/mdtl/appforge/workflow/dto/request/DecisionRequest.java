package com.mdtl.appforge.workflow.dto.request;

import jakarta.validation.constraints.Size;

/** Optional comment for approve / cancel. */
public record DecisionRequest(@Size(max = 2000) String comment) {
}
