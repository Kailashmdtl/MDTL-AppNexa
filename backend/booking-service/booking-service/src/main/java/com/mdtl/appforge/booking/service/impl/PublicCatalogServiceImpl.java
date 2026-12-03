package com.mdtl.appforge.booking.service.impl;

import com.mdtl.appforge.booking.availability.AvailabilityEngine;
import com.mdtl.appforge.booking.availability.AvailabilityModel.StaffSchedule;
import com.mdtl.appforge.booking.dto.response.PublicServiceResponse;
import com.mdtl.appforge.booking.dto.response.SlotResponse;
import com.mdtl.appforge.booking.entity.ServiceEntity;
import com.mdtl.appforge.booking.entity.StaffEntity;
import com.mdtl.appforge.booking.exception.InvalidRequestException;
import com.mdtl.appforge.booking.exception.ResourceNotFoundException;
import com.mdtl.appforge.booking.mapper.BookingMapper;
import com.mdtl.appforge.booking.repository.ServiceRepository;
import com.mdtl.appforge.booking.repository.StaffRepository;
import com.mdtl.appforge.booking.service.PublicCatalogService;
import com.mdtl.appforge.booking.service.SettingsService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;

@Service
public class PublicCatalogServiceImpl implements PublicCatalogService {

    private final ServiceRepository serviceRepository;
    private final StaffRepository staffRepository;
    private final SettingsService settingsService;
    private final ScheduleLoader loader;
    private final AvailabilityEngine engine;

    public PublicCatalogServiceImpl(ServiceRepository serviceRepository, StaffRepository staffRepository,
                                    SettingsService settingsService, ScheduleLoader loader,
                                    AvailabilityEngine engine) {
        this.serviceRepository = serviceRepository;
        this.staffRepository = staffRepository;
        this.settingsService = settingsService;
        this.loader = loader;
        this.engine = engine;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PublicServiceResponse> listServices(Long appId) {
        List<StaffEntity> staff = staffRepository.findAllByApplicationIdOrderByNameAsc(appId);
        return serviceRepository.findAllByApplicationIdAndActiveTrueOrderByNameAsc(appId).stream()
                .map(s -> BookingMapper.toPublic(s, staff)).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PublicServiceResponse getService(Long appId, String slug) {
        return BookingMapper.toPublic(activeService(appId, slug),
                staffRepository.findAllByApplicationIdOrderByNameAsc(appId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<SlotResponse> availability(Long appId, String slug, LocalDate from, LocalDate to, Long staffId) {
        try {
            AvailabilityEngine.validateRange(from, to);
        } catch (IllegalArgumentException e) {
            throw new InvalidRequestException(e.getMessage());
        }
        ServiceEntity service = activeService(appId, slug);
        Set<Long> ids = service.getStaffIds();
        if (staffId != null) {
            if (!ids.contains(staffId)) {
                throw new InvalidRequestException("Staff " + staffId + " does not offer this service");
            }
            ids = Set.of(staffId);
        }
        if (ids.isEmpty()) {
            return List.of();
        }
        List<StaffEntity> staff = staffRepository.findAllByApplicationIdAndIdIn(appId, ids);
        // Widest possible window: any timezone is within +-14h of UTC; pad with 2 days for buffers.
        Instant windowFrom = from.atStartOfDay(ZoneOffset.UTC).toInstant().minus(2, ChronoUnit.DAYS);
        Instant windowTo = to.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().plus(2, ChronoUnit.DAYS);
        List<StaffSchedule> schedules = loader.schedules(staff, windowFrom, windowTo);
        return engine.compute(ScheduleLoader.rules(service), schedules,
                        loader.busy(ids, windowFrom, windowTo, null),
                        ScheduleLoader.rules(settingsService.effective(appId)), from, to).stream()
                .map(s -> new SlotResponse(s.start(), s.end(), s.staffId(), s.remaining())).toList();
    }

    private ServiceEntity activeService(Long appId, String slug) {
        return serviceRepository.findByApplicationIdAndSlug(appId, slug).filter(ServiceEntity::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Service", slug));
    }
}
