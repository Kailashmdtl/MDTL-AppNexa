package com.mdtl.appforge.booking.constants;

import java.util.EnumSet;
import java.util.Set;

/**
 * Booking lifecycle. Allowed transitions:
 * PENDING -> CONFIRMED | CANCELLED; CONFIRMED -> CANCELLED | COMPLETED | NO_SHOW; the others are final.
 */
public enum BookingStatus {
    PENDING, CONFIRMED, CANCELLED, COMPLETED, NO_SHOW;

    /** Statuses that occupy a slot. */
    public static final Set<BookingStatus> ACTIVE = EnumSet.of(PENDING, CONFIRMED);

    public boolean isActive() {
        return ACTIVE.contains(this);
    }

    public boolean canTransitionTo(BookingStatus target) {
        if (target == null || target == this) {
            return false;
        }
        return switch (this) {
            case PENDING -> target == CONFIRMED || target == CANCELLED;
            case CONFIRMED -> target == CANCELLED || target == COMPLETED || target == NO_SHOW;
            default -> false;
        };
    }
}
