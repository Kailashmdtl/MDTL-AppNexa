package com.mdtl.appforge.identity.controller;

import com.mdtl.appforge.identity.dto.response.LoginResponse;
import com.mdtl.appforge.identity.dto.response.UserResponse;
import com.mdtl.appforge.identity.exception.AuthenticationFailedException;
import com.mdtl.appforge.identity.exception.GlobalExceptionHandler;
import com.mdtl.appforge.identity.exception.ResourceNotFoundException;
import com.mdtl.appforge.identity.security.CurrentUser;
import com.mdtl.appforge.identity.service.AuthService;
import com.mdtl.appforge.identity.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class UserControllerTest {

    private UserService userService;
    private AuthService authService;
    private CurrentUser currentUser;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        userService = mock(UserService.class);
        authService = mock(AuthService.class);
        currentUser = mock(CurrentUser.class);
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(new UserController(userService),
                        new AuthController(authService, currentUser))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void createReturns201WithLocation() throws Exception {
        when(userService.create(eq("default"), any())).thenReturn(user(7L));

        mvc.perform(post("/api/v1/users").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"jane\",\"password\":\"abcdefg1\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/users/7"))
                .andExpect(jsonPath("$.username").value("jane"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void createWithWeakPasswordIs400WithFieldError() throws Exception {
        mvc.perform(post("/api/v1/users").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"jane\",\"password\":\"short\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    @Test
    void missingUserIs404() throws Exception {
        when(userService.get("t9", 5L)).thenThrow(new ResourceNotFoundException("User", 5L));
        mvc.perform(get("/api/v1/users/5").header("X-Tenant-Id", "t9"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("User not found: 5"));
    }

    @Test
    void loginReturnsBearerToken() throws Exception {
        when(authService.login(eq("t1"), any()))
                .thenReturn(new LoginResponse("tok", "Bearer", 28800, user(1L)));
        mvc.perform(post("/api/v1/auth/login").header("X-Tenant-Id", "t1").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"jane\",\"password\":\"abcdefg1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("tok"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.user.id").value(1));
    }

    @Test
    void badLoginIs401() throws Exception {
        when(authService.login(any(), any())).thenThrow(new AuthenticationFailedException("Invalid username or password"));
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"jane\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void meUsesSubjectAndTenantFromToken() throws Exception {
        Jwt jwt = Jwt.withTokenValue("t").header("alg", "HS256").subject("3")
                .claim("tenant", "t1").claim("roles", List.of("VIEWER")).build();
        when(currentUser.jwt()).thenReturn(Optional.of(jwt));
        when(authService.me("t1", 3L)).thenReturn(user(3L));
        mvc.perform(get("/api/v1/auth/me")).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(3));
    }

    @Test
    void meWithoutTokenIs401() throws Exception {
        when(currentUser.jwt()).thenReturn(Optional.empty());
        mvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized());
    }

    private static UserResponse user(Long id) {
        return new UserResponse(id, "default", "jane", null, "jane", true, List.of("VIEWER"), null,
                "system", null, null, null);
    }
}
