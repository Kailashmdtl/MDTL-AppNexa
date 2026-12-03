package com.mdtl.appforge.booking.service.impl;

import com.mdtl.appforge.booking.dto.request.StaffRequest;
import com.mdtl.appforge.booking.dto.request.TimeOffRequest;
import com.mdtl.appforge.booking.dto.response.StaffResponse;
import com.mdtl.appforge.booking.dto.response.TimeOffResponse;
import com.mdtl.appforge.booking.entity.StaffEntity;
import com.mdtl.appforge.booking.entity.TimeOffEntity;
import com.mdtl.appforge.booking.exception.InvalidRequestException;
import com.mdtl.appforge.booking.exception.ResourceNotFoundException;
import com.mdtl.appforge.booking.mapper.BookingMapper;
import com.mdtl.appforge.booking.repository.StaffRepository;
import com.mdtl.appforge.booking.repository.TimeOffRepository;
import com.mdtl.appforge.booking.service.SettingsService;
import com.mdtl.appforge.booking.service.StaffService;
import com.mdtl.appforge.booking.validation.ScheduleValidation;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class StaffServiceImpl implements StaffService {

    private final StaffRepository repository;
    private final TimeOffRepository timeOffRepository;
    private final SettingsService settingsService;

    public StaffServiceImpl(StaffRepository repository, TimeOffRepository timeOffRepository,
                            SettingsService settingsService) {
        this.repository = repository;
        this.timeOffRepository = timeOffRepository;
        this.settingsService = settingsService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<StaffResponse> list(String tenantId, Long appId) {
        return repository.findAllByApplicationIdOrderByNameAsc(appId).stream()
                .filter(s -> tenantId.equals(s.getTenantId())).map(BookingMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public StaffResponse get(String tenantId, Long appId, Long id) {
        return BookingMapper.toResponse(load(tenantId, appId, id));
    }

    @Override
    @Transactional
    public StaffResponse create(String tenantId, Long appId, StaffRequest request) {
        StaffEntity e = new StaffEntity();
        e.setTenantId(tenantId);
        e.setApplicationId(appId);
        apply(e, request);
        return BookingMapper.toResponse(repository.save(e));
    }

    @Override
    @Transactional
    public StaffResponse update(String tenantId, Long appId, Long id, StaffRequest request) {
        StaffEntity e = load(tenantId, appId, id);
        apply(e, request);
        return BookingMapper.toResponse(repository.saveAndFlush(e));
    }

    @Override
    @Transactional
    public void delete(String tenantId, Long appId, Long id) {
        repository.delete(load(tenantId, appId, id));
        repository.flush();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TimeOffResponse> listTimeOff(String tenantId, Long appId, Long staffId) {
        load(tenantId, appId, staffId);
        return timeOffRepository.findAllByStaffIdOrderByFromAtAsc(staffId).stream()
                .map(BookingMapper::toResponse).toList();
    }

    @Override
    @Transactional
    public TimeOffResponse createTimeOff(String tenantId, Long appId, Long staffId, TimeOffRequest request) {
        load(tenantId, appId, staffId);
        TimeOffEntity t = new TimeOffEntity();
        t.setStaffId(staffId);
        t.setApplicationId(appId);
        applyTimeOff(t, request);
        return BookingMapper.toResponse(timeOffRepository.save(t));
    }

    @Override
    @Transactional
    public TimeOffResponse updateTimeOff(String tenantId, Long appId, Long staffId, Long id, TimeOffRequest request) {
        load(tenantId, appId, staffId);
        TimeOffEntity t = timeOffRepository.findByIdAndStaffId(id, staffId)
                .orElseThrow(() -> new ResourceNotFoundException("Time off", id));
        applyTimeOff(t, request);
        return BookingMapper.toResponse(timeOffRepository.save(t));
    }

    @Override
    @Transactional
    public void deleteTimeOff(String tenantId, Long appId, Long staffId, Long id) {
        load(tenantId, appId, staffId);
        TimeOffEntity t = timeOffRepository.findByIdAndStaffId(id, staffId)
                .orElseThrow(() -> new ResourceNotFoundException("Time off", id));
        timeOffRepository.delete(t);
    }

    private StaffEntity load(String tenantId, Long appId, Long id) {
        return repository.findByIdAndApplicationId(id, appId).filter(s -> tenantId.equals(s.getTenantId()))
                .orElseThrow(() -> new ResourceNotFoundException("Staff", id));
    }

    private void apply(StaffEntity e, StaffRequest r) {
        e.setName(r.name().trim());
        e.setEmail(r.email());
        String tz = r.timezone() == null || r.timezone().isBlank()
                ? settingsService.effective(e.getApplicationId()).getTimezone() : r.timezone();
        e.setTimezone(ScheduleValidation.timezone(tz));
        e.getWeeklyHours().clear();
        e.getWeeklyHours().addAll(ScheduleValidation.toEntities(r.weeklyHours()));
    }

    private static void applyTimeOff(TimeOffEntity t, TimeOffRequest r) {
        if (!r.from().isBefore(r.to())) {
            throw new InvalidRequestException("Time off 'from' must be before 'to'");
        }
        t.setFromAt(r.from());
        t.setToAt(r.to());
        t.setReason(r.reason());
    }
}
