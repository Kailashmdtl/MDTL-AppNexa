package com.mdtl.appforge.booking.service.impl;

import com.mdtl.appforge.booking.availability.AvailabilityEngine;
import com.mdtl.appforge.booking.availability.AvailabilityModel.BusyBooking;
import com.mdtl.appforge.booking.availability.AvailabilityModel.Slot;
import com.mdtl.appforge.booking.availability.AvailabilityModel.StaffSchedule;
import com.mdtl.appforge.booking.constants.BookingStatus;
import com.mdtl.appforge.booking.dto.request.CreateBookingRequest;
import com.mdtl.appforge.booking.dto.response.BookingConfirmationResponse;
import com.mdtl.appforge.booking.dto.response.BookingResponse;
import com.mdtl.appforge.booking.dto.response.PageResponse;
import com.mdtl.appforge.booking.entity.BookingEntity;
import com.mdtl.appforge.booking.entity.BookingSettingsEntity;
import com.mdtl.appforge.booking.entity.ServiceEntity;
import com.mdtl.appforge.booking.entity.StaffEntity;
import com.mdtl.appforge.booking.exception.BusinessRuleException;
import com.mdtl.appforge.booking.exception.ResourceNotFoundException;
import com.mdtl.appforge.booking.exception.SlotUnavailableException;
import com.mdtl.appforge.booking.mapper.BookingMapper;
import com.mdtl.appforge.booking.repository.BookingRepository;
import com.mdtl.appforge.booking.repository.ServiceRepository;
import com.mdtl.appforge.booking.repository.StaffRepository;
import com.mdtl.appforge.booking.security.MemberTokenService;
import com.mdtl.appforge.booking.service.BookingService;
import com.mdtl.appforge.booking.service.SettingsService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Booking writes. Double-booking is prevented by taking a pessimistic lock on the staff row before re-checking the
 * slot and inserting: concurrent bookings for the same staff member are serialised, the second one sees the first
 * one's row and gets 409. Candidates are locked in ascending id order, so auto-assign cannot deadlock.
 */
@Service
public class BookingServiceImpl implements BookingService {

    private static final Duration WINDOW_PAD = Duration.ofDays(2);
    private static final int MAX_PAGE_SIZE = 500;

    private final BookingRepository bookingRepository;
    private final ServiceRepository serviceRepository;
    private final StaffRepository staffRepository;
    private final SettingsService settingsService;
    private final ScheduleLoader loader;
    private final AvailabilityEngine engine;
    private final MemberTokenService memberTokenService;
    private final ReferenceGenerator referenceGenerator;
    private final Clock clock;

    public BookingServiceImpl(BookingRepository bookingRepository, ServiceRepository serviceRepository,
                              StaffRepository staffRepository, SettingsService settingsService, ScheduleLoader loader,
                              AvailabilityEngine engine, MemberTokenService memberTokenService,
                              ReferenceGenerator referenceGenerator, Clock clock) {
        this.bookingRepository = bookingRepository;
        this.serviceRepository = serviceRepository;
        this.staffRepository = staffRepository;
        this.settingsService = settingsService;
        this.loader = loader;
        this.engine = engine;
        this.memberTokenService = memberTokenService;
        this.referenceGenerator = referenceGenerator;
        this.clock = clock;
    }

    @Override
    @Transactional
    public BookingConfirmationResponse create(Long appId, CreateBookingRequest request, String memberToken) {
        Long memberId = memberToken == null ? null : memberTokenService.verify(memberToken, appId).memberId();
        ServiceEntity service = serviceRepository.findByApplicationIdAndSlug(appId, request.serviceSlug())
                .filter(ServiceEntity::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Service", request.serviceSlug()));
        BookingSettingsEntity settings = settingsService.effective(appId);

        List<Long> candidates;
        if (request.staffId() != null) {
            if (!service.getStaffIds().contains(request.staffId())) {
                throw new BusinessRuleException("Staff " + request.staffId() + " does not offer this service");
            }
            candidates = List.of(request.staffId());
        } else {
            candidates = service.getStaffIds().stream().sorted().toList();
        }

        Instant start = request.start();
        for (Long staffId : candidates) {
            Optional<StaffEntity> locked = staffRepository.lockById(staffId);
            if (locked.isEmpty() || !appId.equals(locked.get().getApplicationId())) {
                continue;
            }
            Optional<Slot> slot = recheck(service, settings, locked.get(), start, null);
            if (slot.isPresent()) {
                BookingEntity b = new BookingEntity();
                b.setTenantId(service.getTenantId());
                b.setApplicationId(appId);
                b.setServiceId(service.getId());
                b.setStaffId(staffId);
                b.setReference(newReference());
                b.setStatus(settings.isAutoConfirm() ? BookingStatus.CONFIRMED : BookingStatus.PENDING);
                b.setStartAt(slot.get().start());
                b.setEndAt(slot.get().end());
                b.setCustomerName(request.customer().name().trim());
                b.setCustomerEmail(request.customer().email().trim());
                b.setCustomerPhone(request.customer().phone());
                b.setNotes(request.notes());
                b.setMemberId(memberId);
                return BookingMapper.toConfirmation(bookingRepository.saveAndFlush(b));
            }
        }
        throw new SlotUnavailableException("The selected time is no longer available");
    }

    @Override
    @Transactional
    public BookingConfirmationResponse cancel(Long appId, String reference, String email) {
        BookingEntity b = bookingRepository.findByApplicationIdAndReference(appId, reference)
                .filter(x -> x.getCustomerEmail().equalsIgnoreCase(email == null ? "" : email.trim()))
                .orElseThrow(() -> new ResourceNotFoundException("Booking", reference));
        if (!b.getStatus().isActive()) {
            throw new BusinessRuleException("Booking is already " + b.getStatus());
        }
        BookingSettingsEntity settings = settingsService.effective(appId);
        Instant deadline = b.getStartAt().minus(Duration.ofHours(settings.getCancellationHours()));
        Instant now = clock.instant();
        if (now.isAfter(deadline)) {
            throw new BusinessRuleException("Bookings can only be cancelled up to "
                    + settings.getCancellationHours() + " hours before the start");
        }
        b.setStatus(BookingStatus.CANCELLED);
        b.setCancelledAt(now);
        return BookingMapper.toConfirmation(bookingRepository.saveAndFlush(b));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<BookingResponse> myBookings(Long appId, String memberToken, int page, int size) {
        Long memberId = memberTokenService.verify(memberToken, appId).memberId();
        Page<BookingEntity> result = bookingRepository.findAllByApplicationIdAndMemberId(appId, memberId,
                pageable(page, size, Sort.by(Sort.Direction.DESC, "startAt")));
        return withNames(result);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<BookingResponse> list(String tenantId, Long appId, Instant from, Instant to, Long staffId,
                                              Long serviceId, BookingStatus status, int page, int size) {
        Page<BookingEntity> result = bookingRepository.findAll(
                BookingRepository.filter(appId, tenantId, from, to, staffId, serviceId, status),
                pageable(page, size, Sort.by(Sort.Direction.ASC, "startAt").and(Sort.by("id"))));
        return withNames(result);
    }

    @Override
    @Transactional(readOnly = true)
    public BookingResponse get(String tenantId, Long appId, Long id) {
        return toResponse(load(tenantId, appId, id));
    }

    @Override
    @Transactional
    public BookingResponse changeStatus(String tenantId, Long appId, Long id, BookingStatus status) {
        BookingEntity b = load(tenantId, appId, id);
        if (!b.getStatus().canTransitionTo(status)) {
            throw new BusinessRuleException("Cannot change booking status from " + b.getStatus() + " to " + status);
        }
        b.setStatus(status);
        if (status == BookingStatus.CANCELLED) {
            b.setCancelledAt(clock.instant());
        }
        return toResponse(bookingRepository.saveAndFlush(b));
    }

    @Override
    @Transactional
    public BookingResponse reschedule(String tenantId, Long appId, Long id, Instant start) {
        BookingEntity b = load(tenantId, appId, id);
        if (!b.getStatus().isActive()) {
            throw new BusinessRuleException("Only PENDING or CONFIRMED bookings can be rescheduled");
        }
        StaffEntity staff = staffRepository.lockById(b.getStaffId())
                .orElseThrow(() -> new ResourceNotFoundException("Staff", b.getStaffId()));
        ServiceEntity service = serviceRepository.findById(b.getServiceId())
                .orElseThrow(() -> new ResourceNotFoundException("Service", b.getServiceId()));
        Slot slot = recheck(service, settingsService.effective(appId), staff, start, b.getId())
                .orElseThrow(() -> new SlotUnavailableException("The selected time is not available"));
        b.setStartAt(slot.start());
        b.setEndAt(slot.end());
        b.setReminderSentAt(null);
        return toResponse(bookingRepository.saveAndFlush(b));
    }

    /** Must be called while holding the staff row lock. */
    private Optional<Slot> recheck(ServiceEntity service, BookingSettingsEntity settings, StaffEntity staff,
                                   Instant start, Long excludeBookingId) {
        Instant from = start.minus(WINDOW_PAD);
        Instant to = start.plus(WINDOW_PAD);
        List<StaffSchedule> schedules = loader.schedules(List.of(staff), from, to);
        List<BusyBooking> busy = loader.busy(List.of(staff.getId()), from, to, excludeBookingId);
        return engine.findSlot(ScheduleLoader.rules(service), schedules.get(0), busy, ScheduleLoader.rules(settings),
                start);
    }

    private String newReference() {
        for (int i = 0; i < 10; i++) {
            String ref = referenceGenerator.next();
            if (!bookingRepository.existsByReference(ref)) {
                return ref;
            }
        }
        throw new IllegalStateException("Could not generate a unique booking reference");
    }

    private BookingEntity load(String tenantId, Long appId, Long id) {
        return bookingRepository.findByIdAndApplicationId(id, appId).filter(b -> tenantId.equals(b.getTenantId()))
                .orElseThrow(() -> new ResourceNotFoundException("Booking", id));
    }

    private static PageRequest pageable(int page, int size, Sort sort) {
        return PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), MAX_PAGE_SIZE), sort);
    }

    private BookingResponse toResponse(BookingEntity b) {
        ServiceEntity svc = serviceRepository.findById(b.getServiceId()).orElse(null);
        String staffName = staffRepository.findById(b.getStaffId()).map(StaffEntity::getName).orElse(null);
        return BookingMapper.toResponse(b, svc, staffName);
    }

    private PageResponse<BookingResponse> withNames(Page<BookingEntity> page) {
        Set<Long> serviceIds = new HashSet<>();
        Set<Long> staffIds = new HashSet<>();
        page.getContent().forEach(b -> {
            serviceIds.add(b.getServiceId());
            staffIds.add(b.getStaffId());
        });
        Map<Long, ServiceEntity> services = ScheduleLoader.byId(
                serviceIds.isEmpty() ? new ArrayList<>() : serviceRepository.findAllById(serviceIds), ServiceEntity::getId);
        Map<Long, StaffEntity> staff = ScheduleLoader.byId(
                staffIds.isEmpty() ? new ArrayList<>() : staffRepository.findAllById(staffIds), StaffEntity::getId);
        return PageResponse.of(page, b -> BookingMapper.toResponse(b,
                services.get(b.getServiceId()),
                Optional.ofNullable(staff.get(b.getStaffId())).map(StaffEntity::getName).orElse(null)));
    }
}
