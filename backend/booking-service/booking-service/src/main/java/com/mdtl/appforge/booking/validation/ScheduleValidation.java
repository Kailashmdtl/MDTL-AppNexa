package com.mdtl.appforge.booking.validation;

import com.mdtl.appforge.booking.availability.AvailabilityModel.TimeRange;
import com.mdtl.appforge.booking.dto.request.TimeRangeDto;
import com.mdtl.appforge.booking.entity.WorkingHours;
import com.mdtl.appforge.booking.exception.InvalidRequestException;

import java.time.DateTimeException;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Timezone and weekly-hours checks/conversions (MON..SUN keys, "HH:mm" windows, from &lt; to, no overlaps). */
public final class ScheduleValidation {

    private ScheduleValidation() {
    }

    public static String dayKey(DayOfWeek d) {
        return d.name().substring(0, 3);
    }

    public static DayOfWeek day(String key) {
        if (key != null) {
            for (DayOfWeek d : DayOfWeek.values()) {
                if (dayKey(d).equalsIgnoreCase(key.trim())) {
                    return d;
                }
            }
        }
        throw new InvalidRequestException("Invalid day '" + key + "': use MON, TUE, WED, THU, FRI, SAT, SUN");
    }

    /** Validates an IANA timezone id and returns its canonical id. */
    public static String timezone(String tz) {
        try {
            return ZoneId.of(tz.trim()).getId();
        } catch (DateTimeException | NullPointerException e) {
            throw new InvalidRequestException("Invalid IANA timezone: " + tz);
        }
    }

    private static LocalTime time(String s) {
        try {
            return LocalTime.parse(s);
        } catch (DateTimeParseException | NullPointerException e) {
            throw new InvalidRequestException("Invalid time '" + s + "': use HH:mm");
        }
    }

    /** Request map to sorted entity rows; rejects bad keys/times, from &gt;= to and overlapping windows. */
    public static List<WorkingHours> toEntities(Map<String, List<TimeRangeDto>> weeklyHours) {
        List<WorkingHours> rows = new ArrayList<>();
        if (weeklyHours == null) {
            return rows;
        }
        Map<DayOfWeek, List<TimeRange>> parsed = new EnumMap<>(DayOfWeek.class);
        for (Map.Entry<String, List<TimeRangeDto>> e : weeklyHours.entrySet()) {
            DayOfWeek d = day(e.getKey());
            List<TimeRange> ranges = parsed.computeIfAbsent(d, k -> new ArrayList<>());
            for (TimeRangeDto r : e.getValue() == null ? List.<TimeRangeDto>of() : e.getValue()) {
                if (r == null) {
                    continue;
                }
                LocalTime from = time(r.from());
                LocalTime to = time(r.to());
                if (!from.isBefore(to)) {
                    throw new InvalidRequestException("Working hours on " + dayKey(d) + ": 'from' must be before 'to'");
                }
                ranges.add(new TimeRange(from, to));
            }
        }
        for (Map.Entry<DayOfWeek, List<TimeRange>> e : parsed.entrySet()) {
            List<TimeRange> ranges = e.getValue();
            ranges.sort(Comparator.comparing(TimeRange::from));
            for (int i = 1; i < ranges.size(); i++) {
                if (ranges.get(i).from().isBefore(ranges.get(i - 1).to())) {
                    throw new InvalidRequestException("Working hours on " + dayKey(e.getKey()) + " overlap");
                }
            }
            for (TimeRange r : ranges) {
                rows.add(new WorkingHours(dayKey(e.getKey()), r.from().toString(), r.to().toString()));
            }
        }
        return rows;
    }

    /** Entity rows to the engine map. */
    public static Map<DayOfWeek, List<TimeRange>> toEngine(List<WorkingHours> rows) {
        Map<DayOfWeek, List<TimeRange>> map = new EnumMap<>(DayOfWeek.class);
        for (WorkingHours h : rows) {
            map.computeIfAbsent(day(h.getDayOfWeek()), k -> new ArrayList<>())
                    .add(new TimeRange(time(h.getFromTime()), time(h.getToTime())));
        }
        return map;
    }

    /** Entity rows to the response map, keys in MON..SUN order. */
    public static Map<String, List<TimeRangeDto>> toResponse(List<WorkingHours> rows) {
        Map<String, List<TimeRangeDto>> map = new LinkedHashMap<>();
        for (DayOfWeek d : DayOfWeek.values()) {
            List<TimeRangeDto> list = rows.stream().filter(h -> dayKey(d).equals(h.getDayOfWeek()))
                    .sorted(Comparator.comparing(WorkingHours::getFromTime))
                    .map(h -> new TimeRangeDto(h.getFromTime(), h.getToTime())).toList();
            if (!list.isEmpty()) {
                map.put(dayKey(d), list);
            }
        }
        return map;
    }
}
