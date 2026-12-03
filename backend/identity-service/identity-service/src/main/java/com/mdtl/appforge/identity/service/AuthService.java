package com.mdtl.appforge.identity.service;

import com.mdtl.appforge.identity.dto.request.ChangeOwnPasswordRequest;
import com.mdtl.appforge.identity.dto.request.LoginRequest;
import com.mdtl.appforge.identity.dto.response.LoginResponse;
import com.mdtl.appforge.identity.dto.response.UserResponse;

public interface AuthService {

    LoginResponse login(String tenantId, LoginRequest request);

    UserResponse me(String tenantId, Long userId);

    void changeOwnPassword(String tenantId, Long userId, ChangeOwnPasswordRequest request);
}
