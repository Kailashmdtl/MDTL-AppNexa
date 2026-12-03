package com.mdtl.appforge.booking.availability;

import com.mdtl.appforge.booking.availability.AvailabilityModel.BookingRules;
import com.mdtl.appforge.booking.availability.AvailabilityModel.BusyBooking;
import com.mdtl.appforge.booking.availability.AvailabilityModel.Interval;
import com.mdtl.appforge.booking.availability.AvailabilityModel.ServiceRules;
import com.mdtl.appforge.booking.availability.AvailabilityModel.Slot;
import com.mdtl.appforge.booking.availability.AvailabilityModel.StaffSchedule;
import com.mdtl.appforge.booking.availability.AvailabilityModel.TimeRange;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Pure slot calculator.
 * <ul>
 *   <li>Each date in [from, to] is a calendar day in the staff member's own IANA timezone; the day's weekly-hours
 *   windows are converted to instants with {@link ZonedDateTime#of} (a window edge in a DST gap moves forward), then
 *   slots are stepped in real elapsed time (instants), so DST days have the right number of slots.</li>
 *   <li>A slot is [start, start + duration); it must end inside the window.</li>
 *   <li>A slot is dropped when it overlaps time off, or when [start, end + service buffer) overlaps
 *   [b.start, b.end + b.buffer) of an active booking of the same staff member — except, for classes
 *   (capacity &gt; 1), bookings of the same service at the same start, which only consume capacity.</li>
 *   <li>A slot must start at or after now + minNotice and (if maxAdvanceDays &gt; 0) not after now + maxAdvanceDays.</li>
 * </ul>
 */
public class AvailabilityEngine {

    public static final int MAX_RANGE_DAYS = 31;

    private final Clock clock;

    public AvailabilityEngine(Clock clock) {
        this.clock = clock;
    }

    /** Throws IllegalArgumentException when to &lt; from or the range covers more than 31 days. */
    public static void validateRange(LocalDate from, LocalDate to) {
        if (from == null || to == null) {
            throw new IllegalArgumentException("'from' and 'to' are required");
        }
        if (to.isBefore(from)) {
            throw new IllegalArgumentException("'to' must not be before 'from'");
        }
        if (ChronoUnit.DAYS.between(from, to) + 1 > MAX_RANGE_DAYS) {
            throw new IllegalArgumentException("The date range may cover at most " + MAX_RANGE_DAYS + " days");
        }
    }

    /** All free slots, sorted by start then staff id. */
    public List<Slot> compute(ServiceRules service, Collection<StaffSchedule> staff, Collection<BusyBooking> bookings,
                              BookingRules rules, LocalDate from, LocalDate to) {
        validateRange(from, to);
        Instant now = clock.instant();
        List<Slot> result = new ArrayList<>();
        for (StaffSchedule s : staff) {
            List<BusyBooking> own = bookings.stream().filter(b -> s.staffId().equals(b.staffId())).toList();
            for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
                slotsForDay(service, s, own, rules, d, now, result);
            }
        }
        result.sort(Comparator.comparing(Slot::start).thenComparing(Slot::staffId));
        return result;
    }

    /**
     * The free slot of this staff member that starts exactly at {@code start}, if any. Used to re-check a slot
     * when booking or rescheduling (pass bookings without the one being moved).
     */
    public Optional<Slot> findSlot(ServiceRules service, StaffSchedule staff, Collection<BusyBooking> bookings,
                                   BookingRules rules, Instant start) {
        Instant now = clock.instant();
        LocalDate day = start.atZone(staff.zone()).toLocalDate();
        List<BusyBooking> own = bookings.stream().filter(b -> staff.staffId().equals(b.staffId())).toList();
        List<Slot> slots = new ArrayList<>();
        for (LocalDate d = day.minusDays(1); !d.isAfter(day.plusDays(1)); d = d.plusDays(1)) {
            slotsForDay(service, staff, own, rules, d, now, slots);
        }
        return slots.stream().filter(sl -> sl.start().equals(start)).findFirst();
    }

    private void slotsForDay(ServiceRules service, StaffSchedule staff, List<BusyBooking> own, BookingRules rules,
                             LocalDate day, Instant now, List<Slot> out) {
        List<TimeRange> windows = staff.weeklyHours().get(day.getDayOfWeek());
        if (windows == null || windows.isEmpty()) {
            return;
        }
        Duration duration = Duration.ofMinutes(service.durationMinutes());
        Instant earliest = now.plus(Duration.ofMinutes(Math.max(0, rules.minNoticeMinutes())));
        Instant latest = rules.maxAdvanceDays() > 0 ? now.plus(Duration.ofDays(rules.maxAdvanceDays())) : null;
        for (TimeRange w : windows) {
            Instant windowStart = ZonedDateTime.of(day, w.from(), staff.zone()).toInstant();
            Instant windowEnd = ZonedDateTime.of(day, w.to(), staff.zone()).toInstant();
            for (Instant start = windowStart; !start.plus(duration).isAfter(windowEnd); start = start.plus(duration)) {
                if (start.isBefore(earliest) || (latest != null && start.isAfter(latest))) {
                    continue;
                }
                Instant end = start.plus(duration);
                int remaining = remaining(service, staff, own, start, end);
                if (remaining > 0 && out.stream().noneMatch(sameSlot(start, staff.staffId()))) {
                    out.add(new Slot(start, end, staff.staffId(), remaining));
                }
            }
        }
    }

    private static java.util.function.Predicate<Slot> sameSlot(Instant start, Long staffId) {
        return sl -> sl.start().equals(start) && sl.staffId().equals(staffId);
    }

    private int remaining(ServiceRules service, StaffSchedule staff, List<BusyBooking> own, Instant start,
                          Instant end) {
        for (Interval off : staff.timeOff()) {
            if (off.overlaps(start, end)) {
                return 0;
            }
        }
        Instant occupiedEnd = end.plus(Duration.ofMinutes(service.bufferMinutes()));
        int taken = 0;
        for (BusyBooking b : own) {
            boolean sameClass = service.capacity() > 1 && service.serviceId() != null
                    && service.serviceId().equals(b.serviceId()) && b.start().equals(start);
            if (sameClass) {
                taken++;
                continue;
            }
            Instant busyEnd = b.end().plus(Duration.ofMinutes(Math.max(0, b.bufferMinutes())));
            if (start.isBefore(busyEnd) && b.start().isBefore(occupiedEnd)) {
                return 0;
            }
        }
        return service.capacity() - taken;
    }
}
