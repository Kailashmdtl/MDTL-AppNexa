package com.mdtl.appforge.application.dto.request;

/** Body of PATCH /applications/{id}/requirements; null or empty clears the requirements. */
public record RequirementsRequest(String requirements) {
}
