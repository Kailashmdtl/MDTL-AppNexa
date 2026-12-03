package com.mdtl.appforge.booking.availability;

import com.mdtl.appforge.booking.availability.AvailabilityModel.BookingRules;
import com.mdtl.appforge.booking.availability.AvailabilityModel.BusyBooking;
import com.mdtl.appforge.booking.availability.AvailabilityModel.Interval;
import com.mdtl.appforge.booking.availability.AvailabilityModel.ServiceRules;
import com.mdtl.appforge.booking.availability.AvailabilityModel.Slot;
import com.mdtl.appforge.booking.availability.AvailabilityModel.StaffSchedule;
import com.mdtl.appforge.booking.availability.AvailabilityModel.TimeRange;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AvailabilityEngineTest {

    /** Friday 2027-01-01 00:00 UTC; 2027-01-04 is a Monday. */
    private static final Instant NOW = Instant.parse("2027-01-01T00:00:00Z");
    private static final LocalDate MON = LocalDate.of(2027, 1, 4);
    private static final BookingRules NO_LIMITS = new BookingRules(0, 0);
    private static final ServiceRules ONE_HOUR = new ServiceRules(1L, 60, 0, 1);

    private static AvailabilityEngine engine(Instant now) {
        return new AvailabilityEngine(Clock.fixed(now, ZoneOffset.UTC));
    }

    private static TimeRange range(String from, String to) {
        return new TimeRange(LocalTime.parse(from), LocalTime.parse(to));
    }

    private static StaffSchedule staff(long id, String zone, DayOfWeek day, TimeRange... ranges) {
        return new StaffSchedule(id, ZoneId.of(zone), Map.of(day, List.of(ranges)), List.of());
    }

    private static StaffSchedule withTimeOff(StaffSchedule s, Interval... off) {
        return new StaffSchedule(s.staffId(), s.zone(), s.weeklyHours(), List.of(off));
    }

    private static Instant t(String iso) {
        return Instant.parse(iso);
    }

    private static List<Instant> starts(List<Slot> slots) {
        return slots.stream().map(Slot::start).toList();
    }

    private static BusyBooking booking(long staffId, long serviceId, String start, String end, int buffer) {
        return new BusyBooking(null, staffId, serviceId, t(start), t(end), buffer);
    }

    @Test
    void weeklyHoursProduceSlotsOfServiceDuration() {
        List<Slot> slots = engine(NOW).compute(ONE_HOUR, List.of(staff(1, "UTC", DayOfWeek.MONDAY, range("09:00", "12:00"))),
                List.of(), NO_LIMITS, MON, MON);
        assertThat(starts(slots)).containsExactly(t("2027-01-04T09:00:00Z"), t("2027-01-04T10:00:00Z"),
                t("2027-01-04T11:00:00Z"));
        assertThat(slots.get(0).end()).isEqualTo(t("2027-01-04T10:00:00Z"));
        assertThat(slots).allMatch(s -> s.remaining() == 1 && s.staffId() == 1L);
    }

    @Test
    void slotMustFitInsideWindowAndSeveralWindowsPerDay() {
        List<Slot> slots = engine(NOW).compute(ONE_HOUR, List.of(staff(1, "UTC", DayOfWeek.MONDAY,
                        range("09:00", "10:30"), range("14:00", "15:00"))),
                List.of(), NO_LIMITS, MON, MON);
        assertThat(starts(slots)).containsExactly(t("2027-01-04T09:00:00Z"), t("2027-01-04T14:00:00Z"));
    }

    @Test
    void dayWithoutHoursHasNoSlots() {
        assertThat(engine(NOW).compute(ONE_HOUR, List.of(staff(1, "UTC", DayOfWeek.TUESDAY, range("09:00", "12:00"))),
                List.of(), NO_LIMITS, MON, MON)).isEmpty();
    }

    @Test
    void staffTimezoneOffsetIsAppliedAndResultIsUtc() {
        List<Slot> slots = engine(NOW).compute(ONE_HOUR,
                List.of(staff(1, "Asia/Kolkata", DayOfWeek.MONDAY, range("09:00", "11:00"))),
                List.of(), NO_LIMITS, MON, MON);
        assertThat(starts(slots)).containsExactly(t("2027-01-04T03:30:00Z"), t("2027-01-04T04:30:00Z"));
    }

    @Test
    void datesAreCalendarDaysInTheStaffTimezone() {
        // Monday 06:00 in Auckland (UTC+13 in January) is Sunday 17:00 UTC.
        List<Slot> slots = engine(NOW).compute(ONE_HOUR,
                List.of(staff(1, "Pacific/Auckland", DayOfWeek.MONDAY, range("06:00", "07:00"))),
                List.of(), NO_LIMITS, MON, MON);
        assertThat(starts(slots)).containsExactly(t("2027-01-03T17:00:00Z"));
    }

    @Test
    void springForwardDayHasOneHourLess() {
        // Europe/London: 2027-03-28 01:00 GMT jumps to 02:00 BST.
        LocalDate day = LocalDate.of(2027, 3, 28);
        List<Slot> slots = engine(NOW).compute(ONE_HOUR,
                List.of(staff(1, "Europe/London", DayOfWeek.SUNDAY, range("00:00", "04:00"))),
                List.of(), NO_LIMITS, day, day);
        assertThat(starts(slots)).containsExactly(t("2027-03-28T00:00:00Z"), t("2027-03-28T01:00:00Z"),
                t("2027-03-28T02:00:00Z"));
    }

    @Test
    void fallBackDayHasOneHourMoreAndNoDuplicates() {
        // Europe/London: 2027-10-31 02:00 BST falls back to 01:00 GMT; 00:00 BST = 23:00Z the day before.
        LocalDate day = LocalDate.of(2027, 10, 31);
        List<Slot> slots = engine(NOW).compute(ONE_HOUR,
                List.of(staff(1, "Europe/London", DayOfWeek.SUNDAY, range("00:00", "04:00"))),
                List.of(), NO_LIMITS, day, day);
        assertThat(starts(slots)).containsExactly(t("2027-10-30T23:00:00Z"), t("2027-10-31T00:00:00Z"),
                t("2027-10-31T01:00:00Z"), t("2027-10-31T02:00:00Z"), t("2027-10-31T03:00:00Z"));
    }

    @Test
    void sameLocalTimeMapsToDifferentUtcAcrossDstChange() {
        // America/New_York switches to EDT on 2027-03-14.
        StaffSchedule ny = new StaffSchedule(1L, ZoneId.of("America/New_York"),
                Map.of(DayOfWeek.FRIDAY, List.of(range("09:00", "10:00")),
                        DayOfWeek.MONDAY, List.of(range("09:00", "10:00"))), List.of());
        List<Slot> slots = engine(NOW).compute(ONE_HOUR, List.of(ny), List.of(), NO_LIMITS,
                LocalDate.of(2027, 3, 12), LocalDate.of(2027, 3, 15));
        assertThat(starts(slots)).containsExactly(t("2027-03-12T14:00:00Z"), t("2027-03-15T13:00:00Z"));
    }

    @Test
    void windowStartingInsideDstGapStartsAtTheShiftedTime() {
        // 01:30 does not exist in London on 2027-03-28; it becomes 02:30 BST = 01:30Z.
        LocalDate day = LocalDate.of(2027, 3, 28);
        List<Slot> slots = engine(NOW).compute(new ServiceRules(1L, 30, 0, 1),
                List.of(staff(1, "Europe/London", DayOfWeek.SUNDAY, range("01:30", "03:00"))),
                List.of(), NO_LIMITS, day, day);
        assertThat(starts(slots)).containsExactly(t("2027-03-28T01:30:00Z"));
    }

    @Test
    void overlappingBookingRemovesOnlyTheSlotsItTouches() {
        StaffSchedule s = staff(1, "UTC", DayOfWeek.MONDAY, range("09:00", "12:00"));
        List<Slot> slots = engine(NOW).compute(ONE_HOUR, List.of(s),
                List.of(booking(1, 1, "2027-01-04T10:30:00Z", "2027-01-04T11:00:00Z", 0)), NO_LIMITS, MON, MON);
        assertThat(starts(slots)).containsExactly(t("2027-01-04T09:00:00Z"), t("2027-01-04T11:00:00Z"));
    }

    @Test
    void touchingBookingDoesNotBlock() {
        StaffSchedule s = staff(1, "UTC", DayOfWeek.MONDAY, range("09:00", "12:00"));
        List<Slot> slots = engine(NOW).compute(ONE_HOUR, List.of(s),
                List.of(booking(1, 1, "2027-01-04T10:00:00Z", "2027-01-04T11:00:00Z", 0)), NO_LIMITS, MON, MON);
        assertThat(starts(slots)).containsExactly(t("2027-01-04T09:00:00Z"), t("2027-01-04T11:00:00Z"));
    }

    @Test
    void bookingOfAnotherStaffMemberDoesNotBlock() {
        StaffSchedule s = staff(1, "UTC", DayOfWeek.MONDAY, range("09:00", "10:00"));
        List<Slot> slots = engine(NOW).compute(ONE_HOUR, List.of(s),
                List.of(booking(2, 1, "2027-01-04T09:00:00Z", "2027-01-04T10:00:00Z", 0)), NO_LIMITS, MON, MON);
        assertThat(slots).hasSize(1);
    }

    @Test
    void serviceBufferAfterNewSlotMustNotHitNextBooking() {
        ServiceRules withBuffer = new ServiceRules(1L, 60, 15, 1);
        StaffSchedule s = staff(1, "UTC", DayOfWeek.MONDAY, range("09:00", "12:00"));
        List<Slot> slots = engine(NOW).compute(withBuffer, List.of(s),
                List.of(booking(1, 1, "2027-01-04T10:00:00Z", "2027-01-04T11:00:00Z", 0)), NO_LIMITS, MON, MON);
        assertThat(starts(slots)).containsExactly(t("2027-01-04T11:00:00Z"));
    }

    @Test
    void bufferOfExistingBookingBlocksFollowingSlot() {
        ServiceRules halfHour = new ServiceRules(1L, 30, 0, 1);
        StaffSchedule s = staff(1, "UTC", DayOfWeek.MONDAY, range("09:00", "11:00"));
        List<Slot> slots = engine(NOW).compute(halfHour, List.of(s),
                List.of(booking(1, 2, "2027-01-04T09:00:00Z", "2027-01-04T10:00:00Z", 15)), NO_LIMITS, MON, MON);
        assertThat(starts(slots)).containsExactly(t("2027-01-04T10:30:00Z"));
    }

    @Test
    void classCapacityCountsBookingsOfSameServiceAndStart() {
        ServiceRules yoga = new ServiceRules(7L, 60, 0, 3);
        StaffSchedule s = staff(1, "UTC", DayOfWeek.MONDAY, range("09:00", "11:00"));
        List<BusyBooking> two = List.of(booking(1, 7, "2027-01-04T09:00:00Z", "2027-01-04T10:00:00Z", 0),
                booking(1, 7, "2027-01-04T09:00:00Z", "2027-01-04T10:00:00Z", 0));
        List<Slot> slots = engine(NOW).compute(yoga, List.of(s), two, NO_LIMITS, MON, MON);
        assertThat(slots).extracting(Slot::remaining).containsExactly(1, 3);

        List<BusyBooking> full = new java.util.ArrayList<>(two);
        full.add(booking(1, 7, "2027-01-04T09:00:00Z", "2027-01-04T10:00:00Z", 0));
        assertThat(starts(engine(NOW).compute(yoga, List.of(s), full, NO_LIMITS, MON, MON)))
                .containsExactly(t("2027-01-04T10:00:00Z"));
    }

    @Test
    void classSlotIsBlockedByAnotherServiceBooking() {
        ServiceRules yoga = new ServiceRules(7L, 60, 0, 3);
        StaffSchedule s = staff(1, "UTC", DayOfWeek.MONDAY, range("09:00", "10:00"));
        assertThat(engine(NOW).compute(yoga, List.of(s),
                List.of(booking(1, 8, "2027-01-04T09:00:00Z", "2027-01-04T10:00:00Z", 0)), NO_LIMITS, MON, MON))
                .isEmpty();
    }

    @Test
    void appointmentIgnoresCapacityRuleForSameService() {
        StaffSchedule s = staff(1, "UTC", DayOfWeek.MONDAY, range("09:00", "10:00"));
        assertThat(engine(NOW).compute(ONE_HOUR, List.of(s),
                List.of(booking(1, 1, "2027-01-04T09:00:00Z", "2027-01-04T10:00:00Z", 0)), NO_LIMITS, MON, MON))
                .isEmpty();
    }

    @Test
    void timeOffRemovesOverlappingSlots() {
        StaffSchedule s = withTimeOff(staff(1, "UTC", DayOfWeek.MONDAY, range("09:00", "12:00")),
                new Interval(t("2027-01-04T10:30:00Z"), t("2027-01-04T10:45:00Z")));
        assertThat(starts(engine(NOW).compute(ONE_HOUR, List.of(s), List.of(), NO_LIMITS, MON, MON)))
                .containsExactly(t("2027-01-04T09:00:00Z"), t("2027-01-04T11:00:00Z"));
    }

    @Test
    void multiDayTimeOffRemovesWholeDays() {
        StaffSchedule s = withTimeOff(staff(1, "UTC", DayOfWeek.MONDAY, range("09:00", "12:00")),
                new Interval(t("2027-01-03T00:00:00Z"), t("2027-01-06T00:00:00Z")));
        assertThat(engine(NOW).compute(ONE_HOUR, List.of(s), List.of(), NO_LIMITS, MON, MON)).isEmpty();
    }

    @Test
    void minimumNoticeAndPastSlotsAreExcluded() {
        StaffSchedule s = staff(1, "UTC", DayOfWeek.MONDAY, range("09:00", "12:00"));
        AvailabilityEngine e = engine(t("2027-01-04T09:30:00Z"));
        assertThat(starts(e.compute(ONE_HOUR, List.of(s), List.of(), NO_LIMITS, MON, MON)))
                .containsExactly(t("2027-01-04T10:00:00Z"), t("2027-01-04T11:00:00Z"));
        assertThat(starts(e.compute(ONE_HOUR, List.of(s), List.of(), new BookingRules(60, 0), MON, MON)))
                .containsExactly(t("2027-01-04T11:00:00Z"));
    }

    @Test
    void maximumAdvanceLimitsHowFarAheadSlotsAreOffered() {
        StaffSchedule s = staff(1, "UTC", DayOfWeek.MONDAY, range("09:00", "12:00"));
        assertThat(engine(NOW).compute(ONE_HOUR, List.of(s), List.of(), new BookingRules(0, 3), MON, MON)).isEmpty();
        assertThat(engine(NOW).compute(ONE_HOUR, List.of(s), List.of(), new BookingRules(0, 4), MON, MON)).hasSize(3);
    }

    @Test
    void severalStaffAreSortedByStartThenStaff() {
        List<Slot> slots = engine(NOW).compute(ONE_HOUR, List.of(
                        staff(2, "UTC", DayOfWeek.MONDAY, range("09:00", "11:00")),
                        staff(1, "UTC", DayOfWeek.MONDAY, range("10:00", "11:00"))),
                List.of(), NO_LIMITS, MON, MON);
        assertThat(slots).extracting(Slot::staffId).containsExactly(2L, 1L, 2L);
        assertThat(starts(slots)).containsExactly(t("2027-01-04T09:00:00Z"), t("2027-01-04T10:00:00Z"),
                t("2027-01-04T10:00:00Z"));
    }

    @Test
    void rangeIsLimitedTo31Days() {
        LocalDate from = LocalDate.of(2027, 1, 1);
        AvailabilityEngine.validateRange(from, from.plusDays(30));
        assertThatThrownBy(() -> AvailabilityEngine.validateRange(from, from.plusDays(31)))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("31");
        assertThatThrownBy(() -> AvailabilityEngine.validateRange(from, from.minusDays(1)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> engine(NOW).compute(ONE_HOUR, List.of(), List.of(), NO_LIMITS, from, from.plusDays(40)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void findSlotMatchesOnlyAlignedFreeStarts() {
        StaffSchedule s = staff(1, "UTC", DayOfWeek.MONDAY, range("09:00", "12:00"));
        AvailabilityEngine e = engine(NOW);
        assertThat(e.findSlot(ONE_HOUR, s, List.of(), NO_LIMITS, t("2027-01-04T10:00:00Z"))).isPresent();
        assertThat(e.findSlot(ONE_HOUR, s, List.of(), NO_LIMITS, t("2027-01-04T10:15:00Z"))).isEmpty();
        assertThat(e.findSlot(ONE_HOUR, s, List.of(), NO_LIMITS, t("2027-01-04T12:00:00Z"))).isEmpty();
        BusyBooking taken = booking(1, 1, "2027-01-04T10:00:00Z", "2027-01-04T11:00:00Z", 0);
        assertThat(e.findSlot(ONE_HOUR, s, List.of(taken), NO_LIMITS, t("2027-01-04T10:00:00Z"))).isEmpty();
    }

    @Test
    void findSlotWorksAcrossUtcMidnightForStaffTimezone() {
        // Monday 06:00 Auckland = Sunday 17:00Z: the UTC date differs from the staff date.
        StaffSchedule s = staff(1, "Pacific/Auckland", DayOfWeek.MONDAY, range("06:00", "08:00"));
        assertThat(engine(NOW).findSlot(ONE_HOUR, s, List.of(), NO_LIMITS, t("2027-01-03T18:00:00Z")))
                .get().extracting(Slot::end).isEqualTo(t("2027-01-03T19:00:00Z"));
    }

    @Test
    void invalidRulesAreRejected() {
        assertThatThrownBy(() -> new ServiceRules(1L, 0, 0, 1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> range("10:00", "09:00")).isInstanceOf(IllegalArgumentException.class);
    }
}
