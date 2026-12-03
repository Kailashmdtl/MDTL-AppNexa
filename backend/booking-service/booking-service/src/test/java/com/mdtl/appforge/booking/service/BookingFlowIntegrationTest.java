package com.mdtl.appforge.booking.service;

import com.mdtl.appforge.booking.client.IntegrationServiceClient;
import com.mdtl.appforge.booking.constants.BookingStatus;
import com.mdtl.appforge.booking.dto.request.CreateBookingRequest;
import com.mdtl.appforge.booking.dto.request.ServiceRequest;
import com.mdtl.appforge.booking.dto.request.SettingsRequest;
import com.mdtl.appforge.booking.dto.request.StaffRequest;
import com.mdtl.appforge.booking.dto.request.TimeOffRequest;
import com.mdtl.appforge.booking.dto.request.TimeRangeDto;
import com.mdtl.appforge.booking.dto.response.BookingConfirmationResponse;
import com.mdtl.appforge.booking.dto.response.BookingResponse;
import com.mdtl.appforge.booking.dto.response.PageResponse;
import com.mdtl.appforge.booking.dto.response.ServiceResponse;
import com.mdtl.appforge.booking.dto.response.SlotResponse;
import com.mdtl.appforge.booking.dto.response.StaffResponse;
import com.mdtl.appforge.booking.exception.BusinessRuleException;
import com.mdtl.appforge.booking.exception.InvalidRequestException;
import com.mdtl.appforge.booking.exception.ResourceNotFoundException;
import com.mdtl.appforge.booking.exception.SlotUnavailableException;
import com.mdtl.appforge.booking.exception.UnauthorizedException;
import com.mdtl.appforge.booking.repository.BookingRepository;
import com.mdtl.appforge.booking.repository.BookingSettingsRepository;
import com.mdtl.appforge.booking.repository.ServiceRepository;
import com.mdtl.appforge.booking.repository.StaffRepository;
import com.mdtl.appforge.booking.repository.TimeOffRepository;
import com.mdtl.appforge.booking.security.TestTokens;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * End-to-end service tests on H2 (real Flyway schema, real transactions and locks) with a fixed clock:
 * now = Friday 2027-01-01T00:00Z; staff work every day 09:00-17:00 UTC; the service is 60 minutes.
 */
@SpringBootTest(properties = "appforge.security.jwt-secret=" + TestTokens.SECRET)
class BookingFlowIntegrationTest {

    static final Instant NOW = Instant.parse("2027-01-01T00:00:00Z");
    static final long APP = 500L;
    static final String TENANT = "default";
    static final Instant MON_10 = Instant.parse("2027-01-04T10:00:00Z");

    @TestConfiguration
    static class FixedClock {
        @Bean
        @Primary
        Clock fixedClock() {
            return Clock.fixed(NOW, ZoneOffset.UTC);
        }
    }

    @MockitoBean
    IntegrationServiceClient integration;

    @Autowired BookingService bookings;
    @Autowired ServiceCatalogService services;
    @Autowired StaffService staff;
    @Autowired SettingsService settings;
    @Autowired PublicCatalogService catalog;
    @Autowired ReminderService reminders;
    @Autowired BookingRepository bookingRepository;
    @Autowired TimeOffRepository timeOffRepository;
    @Autowired ServiceRepository serviceRepository;
    @Autowired StaffRepository staffRepository;
    @Autowired BookingSettingsRepository settingsRepository;

    Long alice;
    Long bob;

    @BeforeEach
    void setUp() {
        bookingRepository.deleteAll();
        timeOffRepository.deleteAll();
        serviceRepository.deleteAll();
        staffRepository.deleteAll();
        settingsRepository.deleteAll();
        alice = createStaff("Alice");
        bob = createStaff("Bob");
        createService("consult", 1, List.of(alice, bob));
        when(integration.publishEvent(anyString(), anyLong(), anyString(), anyMap())).thenReturn(true);
    }

    private Long createStaff(String name) {
        Map<String, List<TimeRangeDto>> hours = new LinkedHashMap<>();
        for (String d : List.of("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN")) {
            hours.put(d, List.of(new TimeRangeDto("09:00", "17:00")));
        }
        StaffResponse r = staff.create(TENANT, APP, new StaffRequest(name, name.toLowerCase() + "@example.com", "UTC", hours));
        return r.id();
    }

    private ServiceResponse createService(String slug, int capacity, List<Long> staffIds) {
        return services.create(TENANT, APP, new ServiceRequest(slug, slug, null, 60, 0, new BigDecimal("500"),
                "INR", capacity, staffIds, true, null, null));
    }

    private static CreateBookingRequest request(String slug, Long staffId, Instant start, String email) {
        return new CreateBookingRequest(slug, staffId, start,
                new CreateBookingRequest.Customer("Customer", email, "+91 90000 00000"), "first visit");
    }

    private BookingConfirmationResponse book(Long staffId, Instant start) {
        return bookings.create(APP, request("consult", staffId, start, "c@example.com"), null);
    }

    @Test
    void bookingIsConfirmedWithUnguessableReferenceAndFirstFreeStaff() {
        BookingConfirmationResponse r = book(null, MON_10);
        assertThat(r.reference()).matches("^BK-[A-HJ-NP-Z2-9]{12}$");
        assertThat(r.status()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(r.start()).isEqualTo(MON_10);
        assertThat(r.end()).isEqualTo(MON_10.plusSeconds(3600));
        assertThat(bookingRepository.findById(r.bookingId()).orElseThrow().getStaffId())
                .isEqualTo(Math.min(alice, bob));

        BookingConfirmationResponse second = book(null, MON_10);
        assertThat(bookingRepository.findById(second.bookingId()).orElseThrow().getStaffId())
                .isEqualTo(Math.max(alice, bob));
        assertThat(second.reference()).isNotEqualTo(r.reference());

        assertThatThrownBy(() -> book(null, MON_10)).isInstanceOf(SlotUnavailableException.class);
    }

    @Test
    void takenStaffMisalignedPastAndUnknownRequestsAreRejected() {
        book(alice, MON_10);
        assertThatThrownBy(() -> book(alice, MON_10)).isInstanceOf(SlotUnavailableException.class);
        assertThatThrownBy(() -> book(alice, MON_10.plusSeconds(900))).isInstanceOf(SlotUnavailableException.class);
        assertThatThrownBy(() -> book(alice, Instant.parse("2026-12-31T10:00:00Z")))
                .isInstanceOf(SlotUnavailableException.class);
        assertThatThrownBy(() -> book(999_999L, MON_10)).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> bookings.create(APP, request("nope", null, MON_10, "c@example.com"), null))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void concurrentBookingsOfTheSameSlotProduceExactlyOneBooking() throws Exception {
        createService("solo", 1, List.of(alice));
        int threads = 8;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<BookingConfirmationResponse>> futures = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            int n = i;
            Callable<BookingConfirmationResponse> task = () -> {
                go.await();
                return bookings.create(APP, request("solo", null, MON_10, "c" + n + "@example.com"), null);
            };
            futures.add(pool.submit(task));
        }
        go.countDown();
        int ok = 0;
        int conflicts = 0;
        for (Future<BookingConfirmationResponse> f : futures) {
            try {
                f.get(30, TimeUnit.SECONDS);
                ok++;
            } catch (java.util.concurrent.ExecutionException e) {
                assertThat(e.getCause()).isInstanceOfAny(SlotUnavailableException.class,
                        PessimisticLockingFailureException.class);
                conflicts++;
            }
        }
        pool.shutdownNow();
        assertThat(ok).isEqualTo(1);
        assertThat(conflicts).isEqualTo(threads - 1);
        assertThat(bookingRepository.findAll()).hasSize(1);
    }

    @Test
    void classCapacityAllowsSeveralCustomersPerSlot() {
        createService("yoga", 2, List.of(alice));
        bookings.create(APP, request("yoga", null, MON_10, "a@example.com"), null);
        List<SlotResponse> slots = catalog.availability(APP, "yoga", LocalDate.of(2027, 1, 4),
                LocalDate.of(2027, 1, 4), null);
        assertThat(slots).filteredOn(s -> s.start().equals(MON_10)).extracting(SlotResponse::remaining)
                .containsExactly(1);
        bookings.create(APP, request("yoga", null, MON_10, "b@example.com"), null);
        assertThatThrownBy(() -> bookings.create(APP, request("yoga", null, MON_10, "c@example.com"), null))
                .isInstanceOf(SlotUnavailableException.class);
    }

    @Test
    void availabilityReflectsBookingsTimeOffAndRangeLimit() {
        LocalDate mon = LocalDate.of(2027, 1, 4);
        assertThat(catalog.availability(APP, "consult", mon, mon, alice)).hasSize(8);
        book(alice, MON_10);
        staff.createTimeOff(TENANT, APP, alice, new TimeOffRequest(Instant.parse("2027-01-04T14:00:00Z"),
                Instant.parse("2027-01-04T16:00:00Z"), "dentist"));
        List<SlotResponse> slots = catalog.availability(APP, "consult", mon, mon, alice);
        assertThat(slots).hasSize(5).noneMatch(s -> s.start().equals(MON_10));
        assertThat(catalog.availability(APP, "consult", mon, mon, null)).hasSize(13);
        assertThatThrownBy(() -> catalog.availability(APP, "consult", mon, mon.plusDays(31), null))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> catalog.availability(APP, "consult", mon, mon, 999_999L))
                .isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void pendingWhenAutoConfirmIsOff() {
        settings.update(TENANT, APP, new SettingsRequest(null, null, null, false, null, null));
        assertThat(book(null, MON_10).status()).isEqualTo(BookingStatus.PENDING);
    }

    @Test
    void cancelOnlyWithMatchingEmailAndInsideWindowThenSlotIsFreeAgain() {
        BookingConfirmationResponse r = book(alice, MON_10);
        assertThatThrownBy(() -> bookings.cancel(APP, r.reference(), "other@example.com"))
                .isInstanceOf(ResourceNotFoundException.class);
        BookingConfirmationResponse cancelled = bookings.cancel(APP, r.reference(), "C@EXAMPLE.COM");
        assertThat(cancelled.status()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(bookingRepository.findById(r.bookingId()).orElseThrow().getCancelledAt()).isEqualTo(NOW);
        assertThatThrownBy(() -> bookings.cancel(APP, r.reference(), "c@example.com"))
                .isInstanceOf(BusinessRuleException.class);
        assertThat(book(alice, MON_10).status()).isEqualTo(BookingStatus.CONFIRMED);
    }

    @Test
    void cancelOutsideWindowIsRejected() {
        settings.update(TENANT, APP, new SettingsRequest(null, null, null, null, 100, null));
        BookingConfirmationResponse r = book(alice, MON_10); // 82h ahead, window is 100h
        assertThatThrownBy(() -> bookings.cancel(APP, r.reference(), "c@example.com"))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("100 hours");
    }

    @Test
    void rescheduleRevalidatesTheNewSlot() {
        BookingConfirmationResponse a = book(alice, MON_10);
        book(alice, MON_10.plusSeconds(7200));
        bookingRepository.findById(a.bookingId()).ifPresent(b -> {
            b.setReminderSentAt(NOW);
            bookingRepository.save(b);
        });
        assertThatThrownBy(() -> bookings.reschedule(TENANT, APP, a.bookingId(), MON_10.plusSeconds(7200)))
                .isInstanceOf(SlotUnavailableException.class);
        assertThatThrownBy(() -> bookings.reschedule(TENANT, APP, a.bookingId(), MON_10.plusSeconds(60)))
                .isInstanceOf(SlotUnavailableException.class);
        // Moving within its own time is allowed (the booking does not block itself).
        assertThat(bookings.reschedule(TENANT, APP, a.bookingId(), MON_10).start()).isEqualTo(MON_10);
        BookingResponse moved = bookings.reschedule(TENANT, APP, a.bookingId(), MON_10.plusSeconds(3600));
        assertThat(moved.start()).isEqualTo(MON_10.plusSeconds(3600));
        assertThat(moved.end()).isEqualTo(MON_10.plusSeconds(7200));
        assertThat(moved.reminderSentAt()).isNull();
        assertThat(moved.staffId()).isEqualTo(alice);

        bookings.changeStatus(TENANT, APP, a.bookingId(), BookingStatus.CANCELLED);
        assertThatThrownBy(() -> bookings.reschedule(TENANT, APP, a.bookingId(), MON_10))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void statusTransitionsAreValidated() {
        settings.update(TENANT, APP, new SettingsRequest(null, null, null, false, null, null));
        Long id = book(alice, MON_10).bookingId();
        assertThatThrownBy(() -> bookings.changeStatus(TENANT, APP, id, BookingStatus.COMPLETED))
                .isInstanceOf(BusinessRuleException.class);
        assertThat(bookings.changeStatus(TENANT, APP, id, BookingStatus.CONFIRMED).status())
                .isEqualTo(BookingStatus.CONFIRMED);
        assertThat(bookings.changeStatus(TENANT, APP, id, BookingStatus.NO_SHOW).status())
                .isEqualTo(BookingStatus.NO_SHOW);
        assertThatThrownBy(() -> bookings.changeStatus(TENANT, APP, id, BookingStatus.CANCELLED))
                .isInstanceOf(BusinessRuleException.class);
        // NO_SHOW frees the slot.
        book(alice, MON_10);
    }

    @Test
    void adminAccessIsScopedByTenantAndApp() {
        Long id = book(alice, MON_10).bookingId();
        assertThat(bookings.get(TENANT, APP, id).serviceName()).isEqualTo("consult");
        assertThatThrownBy(() -> bookings.get("other", APP, id)).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> bookings.get(TENANT, APP + 1, id)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void listFiltersAndPages() {
        book(alice, MON_10);
        book(bob, MON_10);
        book(alice, MON_10.plusSeconds(3600));
        PageResponse<BookingResponse> all = bookings.list(TENANT, APP, null, null, null, null, null, 0, 2);
        assertThat(all.totalElements()).isEqualTo(3);
        assertThat(all.content()).hasSize(2);
        assertThat(all.content().get(0).staffName()).isNotNull();
        assertThat(bookings.list(TENANT, APP, null, null, alice, null, null, 0, 20).totalElements()).isEqualTo(2);
        assertThat(bookings.list(TENANT, APP, MON_10.plusSeconds(1), null, null, null, null, 0, 20)
                .totalElements()).isEqualTo(1);
        assertThat(bookings.list(TENANT, APP, null, null, null, null, BookingStatus.CANCELLED, 0, 20)
                .totalElements()).isZero();
    }

    @Test
    void memberBookingsAreLinkedAndListedWithMemberToken() {
        String token = TestTokens.member(TestTokens.SECRET, 77, APP);
        bookings.create(APP, request("consult", null, MON_10, "m@example.com"), token);
        book(null, MON_10.plusSeconds(3600));
        PageResponse<BookingResponse> mine = bookings.myBookings(APP, token, 0, 20);
        assertThat(mine.content()).hasSize(1);
        assertThat(mine.content().get(0).memberId()).isEqualTo(77L);
        assertThatThrownBy(() -> bookings.myBookings(APP, null, 0, 20)).isInstanceOf(UnauthorizedException.class);
        assertThatThrownBy(() -> bookings.myBookings(APP, TestTokens.member(TestTokens.SECRET, 77, APP + 1), 0, 20))
                .isInstanceOf(UnauthorizedException.class);
        assertThatThrownBy(() -> bookings.create(APP, request("consult", null, MON_10, "x@example.com"), "garbage"))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void remindersAreSentOncePerDueConfirmedBooking() {
        Instant fri10 = Instant.parse("2027-01-01T10:00:00Z");
        BookingConfirmationResponse due = book(alice, fri10);
        book(alice, MON_10); // not due yet (82h ahead, reminder at 24h)
        settings.update(TENANT, APP, new SettingsRequest(null, null, null, false, null, null));
        book(bob, fri10); // PENDING: never reminded

        assertThat(reminders.sendDueReminders()).isEqualTo(1);
        verify(integration, times(1)).publishEvent(eq(TENANT), eq(APP), eq("booking.reminder"),
                any());
        assertThat(bookingRepository.findById(due.bookingId()).orElseThrow().getReminderSentAt()).isEqualTo(NOW);

        assertThat(reminders.sendDueReminders()).isZero();
        verify(integration, times(1)).publishEvent(anyString(), anyLong(), anyString(), anyMap());
    }

    @Test
    void remindersDisabledWhenHoursIsZero() {
        settings.update(TENANT, APP, new SettingsRequest(null, null, null, null, null, 0));
        book(alice, Instant.parse("2027-01-01T10:00:00Z"));
        assertThat(reminders.sendDueReminders()).isZero();
        verify(integration, never()).publishEvent(anyString(), anyLong(), anyString(), anyMap());
    }
}
