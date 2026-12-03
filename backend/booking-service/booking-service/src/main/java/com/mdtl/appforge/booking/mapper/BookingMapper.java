package com.mdtl.appforge.booking.mapper;

import com.mdtl.appforge.booking.dto.response.BookingConfirmationResponse;
import com.mdtl.appforge.booking.dto.response.BookingResponse;
import com.mdtl.appforge.booking.dto.response.PublicServiceResponse;
import com.mdtl.appforge.booking.dto.response.ServiceResponse;
import com.mdtl.appforge.booking.dto.response.SettingsResponse;
import com.mdtl.appforge.booking.dto.response.StaffResponse;
import com.mdtl.appforge.booking.dto.response.TimeOffResponse;
import com.mdtl.appforge.booking.entity.BookingEntity;
import com.mdtl.appforge.booking.entity.BookingSettingsEntity;
import com.mdtl.appforge.booking.entity.ServiceEntity;
import com.mdtl.appforge.booking.entity.StaffEntity;
import com.mdtl.appforge.booking.entity.TimeOffEntity;
import com.mdtl.appforge.booking.validation.ScheduleValidation;

import java.util.Collection;
import java.util.List;

/** Entity to DTO conversions (controllers never return entities). */
public final class BookingMapper {

    private BookingMapper() {
    }

    public static ServiceResponse toResponse(ServiceEntity e) {
        return new ServiceResponse(e.getId(), e.getApplicationId(), e.getName(), e.getSlug(), e.getDescription(),
                e.getDurationMinutes(), e.getBufferMinutes(), e.getPrice(), e.getCurrency(), e.getCapacity(),
                e.getStaffIds().stream().sorted().toList(), e.isActive(), e.getLocationType(), e.getLocation(),
                e.getCreatedAt(), e.getUpdatedAt());
    }

    public static PublicServiceResponse toPublic(ServiceEntity e, Collection<StaffEntity> staff) {
        List<PublicServiceResponse.StaffRef> refs = staff.stream()
                .filter(s -> e.getStaffIds().contains(s.getId()))
                .map(s -> new PublicServiceResponse.StaffRef(s.getId(), s.getName())).toList();
        return new PublicServiceResponse(e.getId(), e.getName(), e.getSlug(), e.getDescription(),
                e.getDurationMinutes(), e.getPrice(), e.getCurrency(), e.getCapacity(), e.getLocationType(),
                e.getLocation(), refs);
    }

    public static StaffResponse toResponse(StaffEntity e) {
        return new StaffResponse(e.getId(), e.getApplicationId(), e.getName(), e.getEmail(), e.getTimezone(),
                ScheduleValidation.toResponse(e.getWeeklyHours()), e.getCreatedAt(), e.getUpdatedAt());
    }

    public static TimeOffResponse toResponse(TimeOffEntity e) {
        return new TimeOffResponse(e.getId(), e.getStaffId(), e.getFromAt(), e.getToAt(), e.getReason());
    }

    public static SettingsResponse toResponse(BookingSettingsEntity e) {
        return new SettingsResponse(e.getApplicationId(), e.getTimezone(), e.getMinNoticeMinutes(),
                e.getMaxAdvanceDays(), e.isAutoConfirm(), e.getCancellationHours(), e.getReminderHoursBefore());
    }

    public static BookingResponse toResponse(BookingEntity e, ServiceEntity service, String staffName) {
        return new BookingResponse(e.getId(), e.getApplicationId(), e.getReference(), e.getServiceId(), service == null ? null : service.getName(), service == null ? null : service.getSlug(),
                e.getStaffId(), staffName, e.getStatus(), e.getStartAt(), e.getEndAt(),
                new BookingResponse.Customer(e.getCustomerName(), e.getCustomerEmail(), e.getCustomerPhone()),
                e.getNotes(), e.getMemberId(), e.getReminderSentAt(), e.getCancelledAt(), e.getCreatedAt(),
                e.getUpdatedAt());
    }

    public static BookingConfirmationResponse toConfirmation(BookingEntity e) {
        return new BookingConfirmationResponse(e.getId(), e.getReference(), e.getStatus(), e.getStartAt(),
                e.getEndAt());
    }
}
