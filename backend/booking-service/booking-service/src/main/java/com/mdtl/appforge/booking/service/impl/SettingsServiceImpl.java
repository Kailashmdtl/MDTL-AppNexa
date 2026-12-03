package com.mdtl.appforge.booking.service.impl;

import com.mdtl.appforge.booking.dto.request.SettingsRequest;
import com.mdtl.appforge.booking.dto.response.SettingsResponse;
import com.mdtl.appforge.booking.entity.BookingSettingsEntity;
import com.mdtl.appforge.booking.exception.ResourceNotFoundException;
import com.mdtl.appforge.booking.mapper.BookingMapper;
import com.mdtl.appforge.booking.repository.BookingSettingsRepository;
import com.mdtl.appforge.booking.service.SettingsService;
import com.mdtl.appforge.booking.validation.ScheduleValidation;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SettingsServiceImpl implements SettingsService {

    private final BookingSettingsRepository repository;

    public SettingsServiceImpl(BookingSettingsRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional(readOnly = true)
    public SettingsResponse get(String tenantId, Long appId) {
        BookingSettingsEntity s = repository.findByApplicationId(appId)
                .orElseGet(() -> BookingSettingsEntity.defaults(tenantId, appId));
        checkTenant(s, tenantId, appId);
        return BookingMapper.toResponse(s);
    }

    @Override
    @Transactional
    public SettingsResponse update(String tenantId, Long appId, SettingsRequest r) {
        BookingSettingsEntity s = repository.findByApplicationId(appId)
                .orElseGet(() -> BookingSettingsEntity.defaults(tenantId, appId));
        checkTenant(s, tenantId, appId);
        if (r.timezone() != null) {
            s.setTimezone(ScheduleValidation.timezone(r.timezone()));
        }
        if (r.minNoticeMinutes() != null) {
            s.setMinNoticeMinutes(r.minNoticeMinutes());
        }
        if (r.maxAdvanceDays() != null) {
            s.setMaxAdvanceDays(r.maxAdvanceDays());
        }
        if (r.autoConfirm() != null) {
            s.setAutoConfirm(r.autoConfirm());
        }
        if (r.cancellationHours() != null) {
            s.setCancellationHours(r.cancellationHours());
        }
        if (r.reminderHoursBefore() != null) {
            s.setReminderHoursBefore(r.reminderHoursBefore());
        }
        return BookingMapper.toResponse(repository.save(s));
    }

    @Override
    @Transactional(readOnly = true)
    public BookingSettingsEntity effective(Long appId) {
        return repository.findByApplicationId(appId)
                .orElseGet(() -> BookingSettingsEntity.defaults(null, appId));
    }

    private static void checkTenant(BookingSettingsEntity s, String tenantId, Long appId) {
        if (s.getTenantId() != null && !s.getTenantId().equals(tenantId)) {
            throw new ResourceNotFoundException("Booking settings of application", appId);
        }
    }
}
