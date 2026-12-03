package com.mdtl.appforge.booking.controller;

import com.mdtl.appforge.booking.constants.BookingStatus;
import com.mdtl.appforge.booking.constants.LocationType;
import com.mdtl.appforge.booking.dto.request.TimeRangeDto;
import com.mdtl.appforge.booking.dto.response.BookingResponse;
import com.mdtl.appforge.booking.dto.response.PageResponse;
import com.mdtl.appforge.booking.dto.response.ServiceResponse;
import com.mdtl.appforge.booking.dto.response.SettingsResponse;
import com.mdtl.appforge.booking.dto.response.StaffResponse;
import com.mdtl.appforge.booking.dto.response.TimeOffResponse;
import com.mdtl.appforge.booking.exception.BusinessRuleException;
import com.mdtl.appforge.booking.exception.DuplicateResourceException;
import com.mdtl.appforge.booking.exception.GlobalExceptionHandler;
import com.mdtl.appforge.booking.exception.ResourceNotFoundException;
import com.mdtl.appforge.booking.exception.SlotUnavailableException;
import com.mdtl.appforge.booking.service.BookingService;
import com.mdtl.appforge.booking.service.ServiceCatalogService;
import com.mdtl.appforge.booking.service.SettingsService;
import com.mdtl.appforge.booking.service.StaffService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AdminControllersTest {

    private static final String BASE = "/api/v1/booking/apps/5";

    private ServiceCatalogService services;
    private StaffService staff;
    private SettingsService settings;
    private BookingService bookings;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        services = mock(ServiceCatalogService.class);
        staff = mock(StaffService.class);
        settings = mock(SettingsService.class);
        bookings = mock(BookingService.class);
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(new CatalogAdminController(services, staff, settings),
                        new BookingAdminController(bookings))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    private static ServiceResponse service() {
        return new ServiceResponse(3L, 5L, "Consult", "consult", null, 60, 10, new BigDecimal("500.00"), "INR", 1,
                List.of(1L), true, LocationType.ONSITE, "Room 1", Instant.EPOCH, null);
    }

    private static BookingResponse booking(BookingStatus status) {
        return new BookingResponse(9L, 5L, "BK-ABC", 3L, "Consult", "consult", 1L, "Alice", status,
                Instant.parse("2027-01-04T10:00:00Z"), Instant.parse("2027-01-04T11:00:00Z"),
                new BookingResponse.Customer("Asha", "asha@example.com", null), null, null, null, null,
                Instant.EPOCH, null);
    }

    @Test
    void createServiceReturns201WithLocationAndUsesTenantHeader() throws Exception {
        when(services.create(eq("t1"), eq(5L), any())).thenReturn(service());
        mvc.perform(post(BASE + "/services").header("X-Tenant-Id", "t1").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Consult\",\"durationMinutes\":60,\"bufferMinutes\":10,\"price\":500,"
                                + "\"capacity\":1,\"staffIds\":[1],\"locationType\":\"ONSITE\",\"location\":\"Room 1\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/booking/apps/5/services/3"))
                .andExpect(jsonPath("$.staffIds[0]").value(1))
                .andExpect(jsonPath("$.currency").value("INR"));
    }

    @Test
    void invalidServiceIs400AndDuplicateSlugIs409() throws Exception {
        mvc.perform(post(BASE + "/services").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"durationMinutes\":0,\"currency\":\"inr\",\"slug\":\"Bad Slug\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.durationMinutes").exists())
                .andExpect(jsonPath("$.fieldErrors.currency").exists())
                .andExpect(jsonPath("$.fieldErrors.slug").exists());
        when(services.create(eq("default"), eq(5L), any())).thenThrow(new DuplicateResourceException("dup"));
        mvc.perform(post(BASE + "/services").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Consult\",\"durationMinutes\":60}"))
                .andExpect(status().isConflict());
    }

    @Test
    void serviceGetUpdateDelete() throws Exception {
        when(services.get("default", 5L, 3L)).thenReturn(service());
        mvc.perform(get(BASE + "/services/3")).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(3));
        when(services.update(eq("default"), eq(5L), eq(3L), any())).thenReturn(service());
        mvc.perform(put(BASE + "/services/3").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Consult\",\"durationMinutes\":60}")).andExpect(status().isOk());
        mvc.perform(delete(BASE + "/services/3")).andExpect(status().isNoContent());
        verify(services).delete("default", 5L, 3L);
        when(services.get("default", 5L, 4L)).thenThrow(new ResourceNotFoundException("Service", 4L));
        mvc.perform(get(BASE + "/services/4")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Service not found: 4"));
    }

    @Test
    void staffWithWeeklyHoursAndTimeOff() throws Exception {
        when(staff.create(eq("default"), eq(5L), any())).thenReturn(new StaffResponse(1L, 5L, "Alice", null,
                "Asia/Kolkata", Map.of("MON", List.of(new TimeRangeDto("09:00", "17:00"))), Instant.EPOCH, null));
        mvc.perform(post(BASE + "/staff").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Alice\",\"timezone\":\"Asia/Kolkata\","
                                + "\"weeklyHours\":{\"MON\":[{\"from\":\"09:00\",\"to\":\"17:00\"}]}}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/booking/apps/5/staff/1"))
                .andExpect(jsonPath("$.weeklyHours.MON[0].from").value("09:00"));
        mvc.perform(post(BASE + "/staff").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Alice\",\"weeklyHours\":{\"MON\":[{\"from\":\"9am\",\"to\":\"17:00\"}]}}"))
                .andExpect(status().isBadRequest());

        when(staff.createTimeOff(eq("default"), eq(5L), eq(1L), any())).thenReturn(new TimeOffResponse(2L, 1L,
                Instant.parse("2027-01-04T00:00:00Z"), Instant.parse("2027-01-05T00:00:00Z"), "leave"));
        mvc.perform(post(BASE + "/staff/1/time-off").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"from\":\"2027-01-04T00:00:00Z\",\"to\":\"2027-01-05T00:00:00Z\",\"reason\":\"leave\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.from").value("2027-01-04T00:00:00Z"));
        mvc.perform(get(BASE + "/staff/1/time-off")).andExpect(status().isOk());
        mvc.perform(delete(BASE + "/staff/1/time-off/2")).andExpect(status().isNoContent());
        verify(staff).deleteTimeOff("default", 5L, 1L, 2L);
    }

    @Test
    void settingsGetAndPut() throws Exception {
        SettingsResponse s = new SettingsResponse(5L, "Asia/Kolkata", 60, 30, true, 24, 12);
        when(settings.get("default", 5L)).thenReturn(s);
        when(settings.update(eq("default"), eq(5L), any())).thenReturn(s);
        mvc.perform(get(BASE + "/settings")).andExpect(status().isOk())
                .andExpect(jsonPath("$.reminderHoursBefore").value(12));
        mvc.perform(put(BASE + "/settings").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"timezone\":\"Asia/Kolkata\",\"minNoticeMinutes\":60}"))
                .andExpect(status().isOk());
        mvc.perform(put(BASE + "/settings").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"maxAdvanceDays\":-1}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listBookingsWithFilters() throws Exception {
        when(bookings.list(eq("default"), eq(5L), eq(Instant.parse("2027-01-01T00:00:00Z")), isNull(), eq(1L),
                isNull(), eq(BookingStatus.CONFIRMED), eq(0), eq(20)))
                .thenReturn(new PageResponse<>(List.of(booking(BookingStatus.CONFIRMED)), 0, 20, 1, 1));
        mvc.perform(get(BASE + "/bookings").param("from", "2027-01-01T00:00:00Z").param("staffId", "1")
                        .param("status", "CONFIRMED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].reference").value("BK-ABC"))
                .andExpect(jsonPath("$.content[0].customer.email").value("asha@example.com"))
                .andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get(BASE + "/bookings").param("status", "WRONG")).andExpect(status().isBadRequest());
    }

    @Test
    void statusChangeAndReschedule() throws Exception {
        when(bookings.changeStatus("default", 5L, 9L, BookingStatus.COMPLETED))
                .thenReturn(booking(BookingStatus.COMPLETED));
        mvc.perform(patch(BASE + "/bookings/9/status").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"COMPLETED\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("COMPLETED"));
        when(bookings.changeStatus("default", 5L, 9L, BookingStatus.PENDING))
                .thenThrow(new BusinessRuleException("Cannot change"));
        mvc.perform(patch(BASE + "/bookings/9/status").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PENDING\"}"))
                .andExpect(status().isUnprocessableEntity());
        mvc.perform(patch(BASE + "/bookings/9/status").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());

        when(bookings.reschedule("default", 5L, 9L, Instant.parse("2027-01-05T10:00:00Z")))
                .thenThrow(new SlotUnavailableException("taken"));
        mvc.perform(put(BASE + "/bookings/9/reschedule").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"start\":\"2027-01-05T10:00:00Z\"}"))
                .andExpect(status().isConflict());
        when(bookings.get("default", 5L, 9L)).thenReturn(booking(BookingStatus.CONFIRMED));
        mvc.perform(get(BASE + "/bookings/9")).andExpect(status().isOk()).andExpect(jsonPath("$.staffName").value("Alice"));
    }
}
