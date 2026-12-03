package com.mdtl.appforge.booking.service.impl;

import com.mdtl.appforge.booking.availability.AvailabilityModel.BookingRules;
import com.mdtl.appforge.booking.availability.AvailabilityModel.BusyBooking;
import com.mdtl.appforge.booking.availability.AvailabilityModel.Interval;
import com.mdtl.appforge.booking.availability.AvailabilityModel.ServiceRules;
import com.mdtl.appforge.booking.availability.AvailabilityModel.StaffSchedule;
import com.mdtl.appforge.booking.constants.BookingStatus;
import com.mdtl.appforge.booking.entity.BookingEntity;
import com.mdtl.appforge.booking.entity.BookingSettingsEntity;
import com.mdtl.appforge.booking.entity.ServiceEntity;
import com.mdtl.appforge.booking.entity.StaffEntity;
import com.mdtl.appforge.booking.entity.TimeOffEntity;
import com.mdtl.appforge.booking.repository.BookingRepository;
import com.mdtl.appforge.booking.repository.ServiceRepository;
import com.mdtl.appforge.booking.repository.TimeOffRepository;
import com.mdtl.appforge.booking.validation.ScheduleValidation;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.ZoneId;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Loads engine inputs (schedules with time off, active bookings with their service buffers) from the database. */
@Component
public class ScheduleLoader {

    private final TimeOffRepository timeOffRepository;
    private final BookingRepository bookingRepository;
    private final ServiceRepository serviceRepository;

    public ScheduleLoader(TimeOffRepository timeOffRepository, BookingRepository bookingRepository,
                          ServiceRepository serviceRepository) {
        this.timeOffRepository = timeOffRepository;
        this.bookingRepository = bookingRepository;
        this.serviceRepository = serviceRepository;
    }

    public static ServiceRules rules(ServiceEntity s) {
        return new ServiceRules(s.getId(), s.getDurationMinutes(), s.getBufferMinutes(), s.getCapacity());
    }

    public static BookingRules rules(BookingSettingsEntity s) {
        return new BookingRules(s.getMinNoticeMinutes(), s.getMaxAdvanceDays());
    }

    public List<StaffSchedule> schedules(Collection<StaffEntity> staff, Instant from, Instant to) {
        if (staff.isEmpty()) {
            return List.of();
        }
        Map<Long, List<Interval>> off = timeOffRepository
                .findOverlapping(staff.stream().map(StaffEntity::getId).toList(), from, to).stream()
                .collect(Collectors.groupingBy(TimeOffEntity::getStaffId,
                        Collectors.mapping(t -> new Interval(t.getFromAt(), t.getToAt()), Collectors.toList())));
        return staff.stream().map(s -> new StaffSchedule(s.getId(), ZoneId.of(s.getTimezone()),
                ScheduleValidation.toEngine(s.getWeeklyHours()), off.getOrDefault(s.getId(), List.of()))).toList();
    }

    /** Active bookings of these staff members overlapping [from, to), optionally without one booking. */
    public List<BusyBooking> busy(Collection<Long> staffIds, Instant from, Instant to, Long excludeBookingId) {
        if (staffIds.isEmpty()) {
            return List.of();
        }
        List<BookingEntity> rows = bookingRepository.findOverlapping(staffIds, BookingStatus.ACTIVE, from, to).stream()
                .filter(b -> !Objects.equals(b.getId(), excludeBookingId)).toList();
        Set<Long> serviceIds = new HashSet<>();
        rows.forEach(b -> serviceIds.add(b.getServiceId()));
        Map<Long, Integer> buffers = new HashMap<>();
        if (!serviceIds.isEmpty()) {
            buffers.putAll(serviceRepository.findAllByIdIn(serviceIds).stream()
                    .collect(Collectors.toMap(ServiceEntity::getId, ServiceEntity::getBufferMinutes)));
        }
        return rows.stream().map(b -> new BusyBooking(b.getId(), b.getStaffId(), b.getServiceId(), b.getStartAt(),
                b.getEndAt(), buffers.getOrDefault(b.getServiceId(), 0))).toList();
    }

    public static <T> Map<Long, T> byId(Collection<T> items, Function<T, Long> id) {
        return items.stream().collect(Collectors.toMap(id, Function.identity(), (a, b) -> a));
    }
}
