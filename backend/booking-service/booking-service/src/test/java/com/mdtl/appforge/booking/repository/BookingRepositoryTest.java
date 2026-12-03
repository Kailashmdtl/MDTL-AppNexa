package com.mdtl.appforge.booking.repository;

import com.mdtl.appforge.booking.constants.BookingStatus;
import com.mdtl.appforge.booking.entity.BookingEntity;
import com.mdtl.appforge.booking.entity.BookingSettingsEntity;
import com.mdtl.appforge.booking.entity.ServiceEntity;
import com.mdtl.appforge.booking.entity.StaffEntity;
import com.mdtl.appforge.booking.entity.TimeOffEntity;
import com.mdtl.appforge.booking.entity.WorkingHours;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Real Flyway schema on H2 (MSSQL mode); each test rolls back. */
@SpringBootTest
@Transactional
class BookingRepositoryTest {

    private static final long APP = 900L;

    @Autowired StaffRepository staffRepository;
    @Autowired ServiceRepository serviceRepository;
    @Autowired BookingRepository bookingRepository;
    @Autowired TimeOffRepository timeOffRepository;
    @Autowired BookingSettingsRepository settingsRepository;
    @Autowired EntityManager em;

    private StaffEntity staff(String name) {
        StaffEntity s = new StaffEntity();
        s.setTenantId("default");
        s.setApplicationId(APP);
        s.setName(name);
        s.setTimezone("Europe/Berlin");
        s.getWeeklyHours().add(new WorkingHours("MON", "09:00", "12:00"));
        s.getWeeklyHours().add(new WorkingHours("MON", "13:00", "17:00"));
        return staffRepository.saveAndFlush(s);
    }

    private ServiceEntity service(String slug, Long staffId) {
        ServiceEntity e = new ServiceEntity();
        e.setTenantId("default");
        e.setApplicationId(APP);
        e.setName(slug);
        e.setSlug(slug);
        e.setDurationMinutes(30);
        e.setPrice(new BigDecimal("12.50"));
        e.getStaffIds().add(staffId);
        return serviceRepository.saveAndFlush(e);
    }

    private BookingEntity booking(ServiceEntity s, Long staffId, String ref, String start, BookingStatus status) {
        BookingEntity b = new BookingEntity();
        b.setTenantId("default");
        b.setApplicationId(APP);
        b.setServiceId(s.getId());
        b.setStaffId(staffId);
        b.setReference(ref);
        b.setStatus(status);
        b.setStartAt(Instant.parse(start));
        b.setEndAt(Instant.parse(start).plusSeconds(1800));
        b.setCustomerName("C");
        b.setCustomerEmail("c@example.com");
        return bookingRepository.saveAndFlush(b);
    }

    @Test
    void staffHoursAndServiceStaffRoundTrip() {
        StaffEntity s = staff("Alice");
        ServiceEntity svc = service("cut", s.getId());
        em.clear();
        StaffEntity loaded = staffRepository.findById(s.getId()).orElseThrow();
        assertThat(loaded.getWeeklyHours()).hasSize(2);
        assertThat(loaded.getCreatedAt()).isNotNull();
        ServiceEntity loadedSvc = serviceRepository.findByApplicationIdAndSlug(APP, "cut").orElseThrow();
        assertThat(loadedSvc.getStaffIds()).containsExactly(s.getId());
        assertThat(loadedSvc.getPrice()).isEqualByComparingTo("12.50");
        assertThat(loadedSvc.getCurrency()).isEqualTo("INR");
        assertThat(serviceRepository.existsByApplicationIdAndSlugAndIdNot(APP, "cut", svc.getId())).isFalse();
        assertThat(staffRepository.lockById(s.getId())).isPresent();
    }

    @Test
    void slugAndReferenceAreUnique() {
        StaffEntity s = staff("Alice");
        ServiceEntity svc = service("cut", s.getId());
        booking(svc, s.getId(), "BK-1", "2027-01-04T09:00:00Z", BookingStatus.CONFIRMED);
        assertThat(bookingRepository.existsByReference("BK-1")).isTrue();
        assertThatThrownBy(() -> booking(svc, s.getId(), "BK-1", "2027-01-04T10:00:00Z", BookingStatus.CONFIRMED))
                .isInstanceOf(DataIntegrityViolationException.class);
        em.clear();
        assertThatThrownBy(() -> service("cut", s.getId())).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void overlapQueriesUseHalfOpenIntervalsAndActiveStatuses() {
        StaffEntity s = staff("Alice");
        ServiceEntity svc = service("cut", s.getId());
        booking(svc, s.getId(), "BK-A", "2027-01-04T09:00:00Z", BookingStatus.CONFIRMED);
        booking(svc, s.getId(), "BK-B", "2027-01-04T10:00:00Z", BookingStatus.CANCELLED);
        List<BookingEntity> hits = bookingRepository.findOverlapping(List.of(s.getId()), BookingStatus.ACTIVE,
                Instant.parse("2027-01-04T09:15:00Z"), Instant.parse("2027-01-04T11:00:00Z"));
        assertThat(hits).extracting(BookingEntity::getReference).containsExactly("BK-A");
        assertThat(bookingRepository.findOverlapping(List.of(s.getId()), BookingStatus.ACTIVE,
                Instant.parse("2027-01-04T09:30:00Z"), Instant.parse("2027-01-04T11:00:00Z"))).isEmpty();

        TimeOffEntity off = new TimeOffEntity();
        off.setStaffId(s.getId());
        off.setApplicationId(APP);
        off.setFromAt(Instant.parse("2027-01-04T12:00:00Z"));
        off.setToAt(Instant.parse("2027-01-04T13:00:00Z"));
        timeOffRepository.saveAndFlush(off);
        assertThat(timeOffRepository.findOverlapping(List.of(s.getId()), Instant.parse("2027-01-04T12:59:00Z"),
                Instant.parse("2027-01-04T14:00:00Z"))).hasSize(1);
        assertThat(timeOffRepository.findOverlapping(List.of(s.getId()), Instant.parse("2027-01-04T13:00:00Z"),
                Instant.parse("2027-01-04T14:00:00Z"))).isEmpty();
    }

    @Test
    void filterSpecificationAndMemberQuery() {
        StaffEntity s = staff("Alice");
        ServiceEntity svc = service("cut", s.getId());
        BookingEntity a = booking(svc, s.getId(), "BK-A", "2027-01-04T09:00:00Z", BookingStatus.CONFIRMED);
        a.setMemberId(5L);
        bookingRepository.saveAndFlush(a);
        booking(svc, s.getId(), "BK-B", "2027-01-05T09:00:00Z", BookingStatus.PENDING);
        assertThat(bookingRepository.findAll(BookingRepository.filter(APP, "default", null, null, null, null,
                BookingStatus.PENDING), PageRequest.of(0, 10)).getTotalElements()).isEqualTo(1);
        assertThat(bookingRepository.findAll(BookingRepository.filter(APP, "other", null, null, null, null, null),
                PageRequest.of(0, 10)).getTotalElements()).isZero();
        assertThat(bookingRepository.findAll(BookingRepository.filter(APP, "default",
                        Instant.parse("2027-01-04T00:00:00Z"), Instant.parse("2027-01-05T00:00:00Z"), s.getId(),
                        svc.getId(), null), PageRequest.of(0, 10)).getContent())
                .extracting(BookingEntity::getReference).containsExactly("BK-A");
        assertThat(bookingRepository.findAllByApplicationIdAndMemberId(APP, 5L, PageRequest.of(0, 10))
                .getTotalElements()).isEqualTo(1);
    }

    @Test
    void reminderClaimSucceedsOnlyOnce() {
        StaffEntity s = staff("Alice");
        ServiceEntity svc = service("cut", s.getId());
        BookingEntity b = booking(svc, s.getId(), "BK-A", "2027-01-04T09:00:00Z", BookingStatus.CONFIRMED);
        Instant now = Instant.parse("2027-01-03T12:00:00Z");
        assertThat(bookingRepository.findReminderCandidates(BookingStatus.CONFIRMED, now,
                now.plusSeconds(86400))).hasSize(1);
        assertThat(bookingRepository.markReminderSent(b.getId(), now)).isEqualTo(1);
        assertThat(bookingRepository.markReminderSent(b.getId(), now)).isZero();
        assertThat(bookingRepository.findReminderCandidates(BookingStatus.CONFIRMED, now,
                now.plusSeconds(86400))).isEmpty();
    }

    @Test
    void settingsDefaultsAndUniquePerApp() {
        BookingSettingsEntity s = settingsRepository.saveAndFlush(BookingSettingsEntity.defaults("default", APP));
        assertThat(settingsRepository.findByApplicationId(APP)).get()
                .extracting(BookingSettingsEntity::getCancellationHours).isEqualTo(24);
        assertThat(s.isAutoConfirm()).isTrue();
        assertThatThrownBy(() -> settingsRepository.saveAndFlush(BookingSettingsEntity.defaults("default", APP)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
