package com.mdtl.appforge.booking.availability;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Immutable inputs and outputs of {@link AvailabilityEngine}. No Spring, no JPA. */
public final class AvailabilityModel {

    private AvailabilityModel() {
    }

    /** A wall-clock window inside one day in the staff timezone; from &lt; to. */
    public record TimeRange(LocalTime from, LocalTime to) {
        public TimeRange {
            Objects.requireNonNull(from);
            Objects.requireNonNull(to);
            if (!from.isBefore(to)) {
                throw new IllegalArgumentException("Working hours 'from' must be before 'to'");
            }
        }
    }

    /** Half-open instant interval [start, end). */
    public record Interval(Instant start, Instant end) {
        public boolean overlaps(Instant s, Instant e) {
            return s.isBefore(end) && start.isBefore(e);
        }
    }

    public record StaffSchedule(Long staffId, ZoneId zone, Map<DayOfWeek, List<TimeRange>> weeklyHours,
                                List<Interval> timeOff) {
        public StaffSchedule {
            weeklyHours = weeklyHours == null ? Map.of() : weeklyHours;
            timeOff = timeOff == null ? List.of() : timeOff;
        }
    }

    /** An active (PENDING/CONFIRMED) booking; it blocks [start, end + bufferMinutes) of its staff. */
    public record BusyBooking(Long bookingId, Long staffId, Long serviceId, Instant start, Instant end,
                              int bufferMinutes) {
    }

    /** capacity 1 = one-to-one appointment, &gt; 1 = class (several customers share the same slot). */
    public record ServiceRules(Long serviceId, int durationMinutes, int bufferMinutes, int capacity) {
        public ServiceRules {
            if (durationMinutes <= 0) {
                throw new IllegalArgumentException("durationMinutes must be positive");
            }
            bufferMinutes = Math.max(0, bufferMinutes);
            capacity = Math.max(1, capacity);
        }
    }

    /** maxAdvanceDays &lt;= 0 means no limit. */
    public record BookingRules(int minNoticeMinutes, int maxAdvanceDays) {
    }

    public record Slot(Instant start, Instant end, Long staffId, int remaining) {
    }
}
