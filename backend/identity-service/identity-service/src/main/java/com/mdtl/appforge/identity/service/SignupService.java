package com.mdtl.appforge.identity.service;

import com.mdtl.appforge.identity.dto.request.SignupRequest;
import com.mdtl.appforge.identity.dto.response.LoginResponse;

public interface SignupService {

    /** Creates a new organization with the caller as its ADMIN and logs them in. Never joins an existing one. */
    LoginResponse signup(SignupRequest request);
}
