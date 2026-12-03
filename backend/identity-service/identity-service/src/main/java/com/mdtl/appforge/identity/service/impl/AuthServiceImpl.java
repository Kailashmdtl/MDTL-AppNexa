package com.mdtl.appforge.identity.service.impl;

import com.mdtl.appforge.identity.dto.request.ChangeOwnPasswordRequest;
import com.mdtl.appforge.identity.dto.request.LoginRequest;
import com.mdtl.appforge.identity.dto.response.LoginResponse;
import com.mdtl.appforge.identity.dto.response.UserResponse;
import com.mdtl.appforge.identity.entity.UserEntity;
import com.mdtl.appforge.identity.exception.AuthenticationFailedException;
import com.mdtl.appforge.identity.exception.BusinessRuleException;
import com.mdtl.appforge.identity.exception.ResourceNotFoundException;
import com.mdtl.appforge.identity.mapper.UserMapper;
import com.mdtl.appforge.identity.repository.UserRepository;
import com.mdtl.appforge.identity.security.JwtTokenService;
import com.mdtl.appforge.identity.service.AuthService;
import com.mdtl.appforge.identity.validation.PasswordValidator;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@Transactional
public class AuthServiceImpl implements AuthService {

    static final String BAD_CREDENTIALS = "Invalid username or password";

    private final UserRepository repository;
    private final UserMapper mapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService tokens;

    public AuthServiceImpl(UserRepository repository, UserMapper mapper, PasswordEncoder passwordEncoder,
                           JwtTokenService tokens) {
        this.repository = repository;
        this.mapper = mapper;
        this.passwordEncoder = passwordEncoder;
        this.tokens = tokens;
    }

    @Override
    public LoginResponse login(String tenantId, LoginRequest request) {
        UserEntity u = repository.findByTenantIdAndUsernameIgnoreCase(tenantId, request.username().trim())
                .orElseThrow(() -> new AuthenticationFailedException(BAD_CREDENTIALS));
        if (!passwordEncoder.matches(request.password(), u.getPasswordHash())) {
            throw new AuthenticationFailedException(BAD_CREDENTIALS);
        }
        if (!u.isEnabled()) {
            throw new AuthenticationFailedException("Account is disabled");
        }
        u.setLastLoginAt(Instant.now());
        u = repository.save(u);
        String token = tokens.issue(u.getId(), u.getUsername(), u.getTenantId(), mapper.roleCodes(u));
        return new LoginResponse(token, "Bearer", tokens.ttlSeconds(), mapper.toResponse(u));
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse me(String tenantId, Long userId) {
        return mapper.toResponse(find(tenantId, userId));
    }

    @Override
    public void changeOwnPassword(String tenantId, Long userId, ChangeOwnPasswordRequest request) {
        UserEntity u = find(tenantId, userId);
        if (!passwordEncoder.matches(request.currentPassword(), u.getPasswordHash())) {
            throw new AuthenticationFailedException("Current password is wrong");
        }
        if (!PasswordValidator.isStrong(request.newPassword())) {
            throw new BusinessRuleException("Password must be at least 8 characters and contain a letter and a digit");
        }
        u.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        u.setUpdatedBy(String.valueOf(userId));
        repository.save(u);
    }

    private UserEntity find(String tenantId, Long id) {
        return repository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("User", id));
    }
}
