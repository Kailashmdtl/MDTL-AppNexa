package com.mdtl.appforge.identity.controller;

import com.mdtl.appforge.identity.constants.ApiPaths;
import com.mdtl.appforge.identity.dto.request.SignupRequest;
import com.mdtl.appforge.identity.dto.response.LoginResponse;
import com.mdtl.appforge.identity.service.SignupService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "Auth")
public class SignupController {

    private final SignupService service;

    public SignupController(SignupService service) {
        this.service = service;
    }

    @PostMapping(ApiPaths.SIGNUP)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create an organization and its first admin; returns a Bearer JWT (public)")
    public LoginResponse signup(@Valid @RequestBody SignupRequest request) {
        return service.signup(request);
    }
}
