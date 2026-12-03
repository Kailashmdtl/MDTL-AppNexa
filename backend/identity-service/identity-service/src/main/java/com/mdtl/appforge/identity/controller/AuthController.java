package com.mdtl.appforge.identity.controller;

import com.mdtl.appforge.identity.constants.ApiPaths;
import com.mdtl.appforge.identity.constants.JwtClaims;
import com.mdtl.appforge.identity.dto.request.ChangeOwnPasswordRequest;
import com.mdtl.appforge.identity.dto.request.LoginRequest;
import com.mdtl.appforge.identity.dto.response.LoginResponse;
import com.mdtl.appforge.identity.dto.response.UserResponse;
import com.mdtl.appforge.identity.exception.AuthenticationFailedException;
import com.mdtl.appforge.identity.security.CurrentUser;
import com.mdtl.appforge.identity.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(ApiPaths.AUTH)
@Tag(name = "Auth")
public class AuthController {

    private final AuthService service;
    private final CurrentUser currentUser;

    public AuthController(AuthService service, CurrentUser currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @PostMapping("/login")
    @Operation(summary = "Log in with username/password; returns a Bearer JWT (public)")
    public LoginResponse login(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @Valid @RequestBody LoginRequest request) {
        return service.login(tenantId, request);
    }

    @GetMapping("/me")
    @Operation(summary = "The user of the bearer token")
    public UserResponse me() {
        Jwt jwt = requireJwt();
        return service.me(jwt.getClaimAsString(JwtClaims.TENANT), Long.valueOf(jwt.getSubject()));
    }

    @PutMapping("/me/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Change my own password")
    public void changeOwnPassword(@Valid @RequestBody ChangeOwnPasswordRequest request) {
        Jwt jwt = requireJwt();
        service.changeOwnPassword(jwt.getClaimAsString(JwtClaims.TENANT), Long.valueOf(jwt.getSubject()), request);
    }

    private Jwt requireJwt() {
        return currentUser.jwt().orElseThrow(() -> new AuthenticationFailedException("A bearer token is required"));
    }
}
