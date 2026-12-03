package com.mdtl.appforge.booking.service.impl;

import com.mdtl.appforge.booking.client.IntegrationServiceClient;
import com.mdtl.appforge.booking.constants.BookingStatus;
import com.mdtl.appforge.booking.entity.BookingEntity;
import com.mdtl.appforge.booking.entity.BookingSettingsEntity;
import com.mdtl.appforge.booking.entity.ServiceEntity;
import com.mdtl.appforge.booking.entity.StaffEntity;
import com.mdtl.appforge.booking.repository.BookingRepository;
import com.mdtl.appforge.booking.repository.BookingSettingsRepository;
import com.mdtl.appforge.booking.repository.ServiceRepository;
import com.mdtl.appforge.booking.repository.StaffRepository;
import com.mdtl.appforge.booking.service.ReminderService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Reminds each CONFIRMED booking once, reminderHoursBefore (app setting, 0 = off) before its start.
 * The reminder is claimed first (conditional UPDATE of reminder_sent_at in its own committed transaction), then the
 * event is published best-effort, so concurrent instances never send the same reminder twice.
 */
@Service
public class ReminderServiceImpl implements ReminderService {

    public static final String EVENT = "booking.reminder";
    /** Largest allowed reminderHoursBefore (SettingsRequest max). */
    static final Duration MAX_HORIZON = Duration.ofHours(168);

    private final BookingRepository bookingRepository;
    private final BookingSettingsRepository settingsRepository;
    private final ServiceRepository serviceRepository;
    private final StaffRepository staffRepository;
    private final IntegrationServiceClient integration;
    private final TransactionTemplate tx;
    private final Clock clock;

    public ReminderServiceImpl(BookingRepository bookingRepository, BookingSettingsRepository settingsRepository,
                               ServiceRepository serviceRepository, StaffRepository staffRepository,
                               IntegrationServiceClient integration, PlatformTransactionManager txManager,
                               Clock clock) {
        this.bookingRepository = bookingRepository;
        this.settingsRepository = settingsRepository;
        this.serviceRepository = serviceRepository;
        this.staffRepository = staffRepository;
        this.integration = integration;
        this.tx = new TransactionTemplate(txManager);
        this.clock = clock;
    }

    @Override
    public int sendDueReminders() {
        Instant now = clock.instant();
        List<BookingEntity> candidates = bookingRepository.findReminderCandidates(BookingStatus.CONFIRMED, now,
                now.plus(MAX_HORIZON));
        if (candidates.isEmpty()) {
            return 0;
        }
        Map<Long, BookingSettingsEntity> settings = settingsRepository.findAllByApplicationIdIn(
                        candidates.stream().map(BookingEntity::getApplicationId).distinct().toList()).stream()
                .collect(Collectors.toMap(BookingSettingsEntity::getApplicationId, Function.identity()));
        int sent = 0;
        for (BookingEntity b : candidates) {
            int hours = settings.containsKey(b.getApplicationId())
                    ? settings.get(b.getApplicationId()).getReminderHoursBefore()
                    : BookingSettingsEntity.DEFAULT_REMINDER_HOURS_BEFORE;
            if (hours <= 0 || b.getStartAt().isAfter(now.plus(Duration.ofHours(hours)))) {
                continue;
            }
            Integer claimed = tx.execute(s -> bookingRepository.markReminderSent(b.getId(), now));
            if (claimed == null || claimed != 1) {
                continue;
            }
            integration.publishEvent(b.getTenantId(), b.getApplicationId(), EVENT, payload(b));
            sent++;
        }
        return sent;
    }

    private Map<String, Object> payload(BookingEntity b) {
        Map<String, Object> p = new LinkedHashMap<>();
        p.put("bookingId", b.getId());
        p.put("reference", b.getReference());
        p.put("serviceId", b.getServiceId());
        p.put("serviceName", serviceRepository.findById(b.getServiceId()).map(ServiceEntity::getName).orElse(null));
        p.put("staffId", b.getStaffId());
        p.put("staffName", staffRepository.findById(b.getStaffId()).map(StaffEntity::getName).orElse(null));
        p.put("start", b.getStartAt().toString());
        p.put("end", b.getEndAt().toString());
        p.put("customerName", b.getCustomerName());
        p.put("customerEmail", b.getCustomerEmail());
        return p;
    }
}
