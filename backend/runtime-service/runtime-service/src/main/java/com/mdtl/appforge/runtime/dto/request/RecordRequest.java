package com.mdtl.appforge.runtime.dto.request;

import jakarta.validation.constraints.NotNull;

import java.util.Map;

/** version is optional on update; when given it must match the stored version (optimistic lock). */
public record RecordRequest(@NotNull Map<String, Object> data, Long version) {
}
