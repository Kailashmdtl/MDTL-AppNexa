package com.mdtl.appforge.booking.controller;

import com.mdtl.appforge.booking.constants.BookingStatus;
import com.mdtl.appforge.booking.constants.LocationType;
import com.mdtl.appforge.booking.dto.response.BookingConfirmationResponse;
import com.mdtl.appforge.booking.dto.response.PageResponse;
import com.mdtl.appforge.booking.dto.response.PublicServiceResponse;
import com.mdtl.appforge.booking.dto.response.SlotResponse;
import com.mdtl.appforge.booking.exception.BusinessRuleException;
import com.mdtl.appforge.booking.exception.GlobalExceptionHandler;
import com.mdtl.appforge.booking.exception.InvalidRequestException;
import com.mdtl.appforge.booking.exception.SlotUnavailableException;
import com.mdtl.appforge.booking.exception.UnauthorizedException;
import com.mdtl.appforge.booking.service.BookingService;
import com.mdtl.appforge.booking.service.PublicCatalogService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PublicBookingControllerTest {

    private static final String BASE = "/api/v1/public/apps/5";
    private static final String BOOKING_JSON = """
            {"serviceSlug":"consult","start":"2027-01-04T10:00:00Z",
             "customer":{"name":"Asha","email":"asha@example.com","phone":"123"},"notes":"hi"}""";

    private PublicCatalogService catalog;
    private BookingService bookings;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        catalog = mock(PublicCatalogService.class);
        bookings = mock(BookingService.class);
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(new PublicBookingController(catalog, bookings))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void listsServices() throws Exception {
        when(catalog.listServices(5L)).thenReturn(List.of(new PublicServiceResponse(1L, "Consult", "consult", null,
                60, new BigDecimal("500.00"), "INR", 1, LocationType.ONLINE, null,
                List.of(new PublicServiceResponse.StaffRef(3L, "Alice")))));
        mvc.perform(get(BASE + "/services"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].slug").value("consult"))
                .andExpect(jsonPath("$[0].staff[0].name").value("Alice"))
                .andExpect(jsonPath("$[0].price").value(500.00));
    }

    @Test
    void availabilityReturnsUtcSlots() throws Exception {
        when(catalog.availability(5L, "consult", LocalDate.of(2027, 1, 4), LocalDate.of(2027, 1, 5), 3L))
                .thenReturn(List.of(new SlotResponse(Instant.parse("2027-01-04T10:00:00Z"),
                        Instant.parse("2027-01-04T11:00:00Z"), 3L, 1)));
        mvc.perform(get(BASE + "/services/consult/availability")
                        .param("from", "2027-01-04").param("to", "2027-01-05").param("staffId", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].start").value("2027-01-04T10:00:00Z"))
                .andExpect(jsonPath("$[0].end").value("2027-01-04T11:00:00Z"))
                .andExpect(jsonPath("$[0].staffId").value(3))
                .andExpect(jsonPath("$[0].remaining").value(1));
    }

    @Test
    void availabilityErrorsAre400() throws Exception {
        mvc.perform(get(BASE + "/services/consult/availability").param("from", "2027-01-04"))
                .andExpect(status().isBadRequest());
        mvc.perform(get(BASE + "/services/consult/availability").param("from", "04/01/2027").param("to", "x"))
                .andExpect(status().isBadRequest());
        when(catalog.availability(any(), any(), any(), any(), any()))
                .thenThrow(new InvalidRequestException("The date range may cover at most 31 days"));
        mvc.perform(get(BASE + "/services/consult/availability").param("from", "2027-01-01").param("to", "2027-03-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("The date range may cover at most 31 days"));
    }

    @Test
    void bookReturns201WithConfirmation() throws Exception {
        when(bookings.create(eq(5L), any(), isNull())).thenReturn(new BookingConfirmationResponse(9L,
                "BK-ABCDEFGHJKLM", BookingStatus.CONFIRMED, Instant.parse("2027-01-04T10:00:00Z"),
                Instant.parse("2027-01-04T11:00:00Z")));
        mvc.perform(post(BASE + "/bookings").contentType(MediaType.APPLICATION_JSON).content(BOOKING_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.bookingId").value(9))
                .andExpect(jsonPath("$.reference").value("BK-ABCDEFGHJKLM"))
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.start").value("2027-01-04T10:00:00Z"));
    }

    @Test
    void bookPassesMemberTokenFromBearerHeader() throws Exception {
        when(bookings.create(eq(5L), any(), eq("tok"))).thenReturn(new BookingConfirmationResponse(9L, "BK-X",
                BookingStatus.CONFIRMED, Instant.EPOCH, Instant.EPOCH));
        mvc.perform(post(BASE + "/bookings").header("Authorization", "Bearer tok")
                        .contentType(MediaType.APPLICATION_JSON).content(BOOKING_JSON))
                .andExpect(status().isCreated());
        verify(bookings).create(eq(5L), any(), eq("tok"));
    }

    @Test
    void takenSlotIs409AndInvalidBodyIs400() throws Exception {
        when(bookings.create(any(), any(), any())).thenThrow(new SlotUnavailableException("taken"));
        mvc.perform(post(BASE + "/bookings").contentType(MediaType.APPLICATION_JSON).content(BOOKING_JSON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
        mvc.perform(post(BASE + "/bookings").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"serviceSlug\":\"consult\",\"customer\":{\"name\":\"A\",\"email\":\"bad\"}}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.start").exists())
                .andExpect(jsonPath("$.fieldErrors['customer.email']").exists());
    }

    @Test
    void cancelOutsideWindowIs422() throws Exception {
        when(bookings.cancel(5L, "BK-1", "a@example.com")).thenThrow(new BusinessRuleException("too late"));
        mvc.perform(post(BASE + "/bookings/BK-1/cancel").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"a@example.com\"}"))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void myBookingsWithoutTokenIs401() throws Exception {
        when(bookings.myBookings(eq(5L), isNull(), eq(0), eq(20))).thenThrow(new UnauthorizedException("token"));
        mvc.perform(get(BASE + "/my/bookings")).andExpect(status().isUnauthorized());
        when(bookings.myBookings(eq(5L), eq("t"), eq(0), eq(20)))
                .thenReturn(new PageResponse<>(List.of(), 0, 20, 0, 0));
        mvc.perform(get(BASE + "/my/bookings").header("Authorization", "Bearer t"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }
}
