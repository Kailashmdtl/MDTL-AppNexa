package com.mdtl.appforge.booking.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Security on: admin needs a platform JWT (member tokens rejected); public endpoints are open. */
@SpringBootTest(properties = {
        "appforge.security.enabled=true",
        "appforge.security.jwt-secret=" + TestTokens.SECRET
})
class SecurityConfigTest {

    private static final String ADMIN = "/api/v1/booking/apps/321/services";
    private static final String PUBLIC = "/api/v1/public/apps/321/services";

    @Autowired
    WebApplicationContext context;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void adminWithoutTokenIs401() throws Exception {
        mvc.perform(get(ADMIN)).andExpect(status().isUnauthorized());
    }

    @Test
    void adminWithPlatformTokenIs200() throws Exception {
        mvc.perform(get(ADMIN).header("Authorization", "Bearer " + TestTokens.platform(TestTokens.SECRET, "u1")))
                .andExpect(status().isOk());
    }

    @Test
    void adminWithMemberTokenIs401() throws Exception {
        mvc.perform(get(ADMIN).header("Authorization", "Bearer " + TestTokens.member(TestTokens.SECRET, 1, 321)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void publicIsOpenAndIgnoresAuthorizationHeader() throws Exception {
        mvc.perform(get(PUBLIC)).andExpect(status().isOk());
        mvc.perform(get(PUBLIC).header("Authorization", "Bearer not-a-jwt")).andExpect(status().isOk());
    }

    @Test
    void memberEndpointUsesMemberToken() throws Exception {
        mvc.perform(get(PUBLIC.replace("/services", "/my/bookings"))).andExpect(status().isUnauthorized());
        mvc.perform(get(PUBLIC.replace("/services", "/my/bookings"))
                        .header("Authorization", "Bearer " + TestTokens.member(TestTokens.SECRET, 1, 321)))
                .andExpect(status().isOk());
    }

    @Test
    void healthIsOpen() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }
}
