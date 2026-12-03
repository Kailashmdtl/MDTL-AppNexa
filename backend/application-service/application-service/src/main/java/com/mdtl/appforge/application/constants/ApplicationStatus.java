package com.mdtl.appforge.application.constants;

import java.util.EnumSet;
import java.util.Set;

/** Lifecycle of an application: DRAFT -> PUBLISHED -> ARCHIVED (and back to DRAFT). */
public enum ApplicationStatus {
    DRAFT, PUBLISHED, ARCHIVED;

    public Set<ApplicationStatus> allowedNext() {
        return switch (this) {
            case DRAFT -> EnumSet.of(PUBLISHED, ARCHIVED);
            case PUBLISHED -> EnumSet.of(DRAFT, ARCHIVED);
            case ARCHIVED -> EnumSet.of(DRAFT);
        };
    }

    public boolean canMoveTo(ApplicationStatus target) {
        return allowedNext().contains(target);
    }
}
