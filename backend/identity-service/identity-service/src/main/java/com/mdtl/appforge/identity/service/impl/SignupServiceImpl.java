package com.mdtl.appforge.identity.service.impl;

import com.mdtl.appforge.identity.constants.ApiPaths;
import com.mdtl.appforge.identity.dto.request.CreateUserRequest;
import com.mdtl.appforge.identity.dto.request.LoginRequest;
import com.mdtl.appforge.identity.dto.request.SignupRequest;
import com.mdtl.appforge.identity.dto.response.LoginResponse;
import com.mdtl.appforge.identity.entity.OrganizationEntity;
import com.mdtl.appforge.identity.exception.BusinessRuleException;
import com.mdtl.appforge.identity.exception.DuplicateResourceException;
import com.mdtl.appforge.identity.repository.OrganizationRepository;
import com.mdtl.appforge.identity.repository.UserRepository;
import com.mdtl.appforge.identity.service.AuthService;
import com.mdtl.appforge.identity.service.SignupService;
import com.mdtl.appforge.identity.service.UserService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.time.Instant;
import java.util.Locale;
import java.util.Set;

@Service
@Transactional
public class SignupServiceImpl implements SignupService {

    private final OrganizationRepository organizations;
    private final UserRepository users;
    private final UserService userService;
    private final AuthService authService;
    private final boolean enabled;

    public SignupServiceImpl(OrganizationRepository organizations, UserRepository users, UserService userService,
                             AuthService authService, @Value("${appforge.signup.enabled:true}") boolean enabled) {
        this.organizations = organizations;
        this.users = users;
        this.userService = userService;
        this.authService = authService;
        this.enabled = enabled;
    }

    @Override
    public LoginResponse signup(SignupRequest request) {
        if (!enabled) {
            throw new BusinessRuleException("Sign-up is closed. Ask your administrator for an account");
        }
        String tenantId = toCode(request.organization());
        if (tenantId.length() < 2) {
            throw new BusinessRuleException("The organization name needs at least 2 letters or digits");
        }
        if (ApiPaths.DEFAULT_TENANT.equals(tenantId) || organizations.existsById(tenantId)
                || users.countByTenantId(tenantId) > 0) {
            throw new DuplicateResourceException(
                    "This organization already exists. Ask its administrator to add you, or use another name");
        }
        OrganizationEntity org = new OrganizationEntity();
        org.setTenantId(tenantId);
        org.setName(request.organization().trim());
        org.setCreatedAt(Instant.now());
        organizations.saveAndFlush(org);

        String email = request.email().trim().toLowerCase(Locale.ROOT);
        userService.create(tenantId, new CreateUserRequest(email, email, request.displayName().trim(),
                request.password(), Set.of("ADMIN")));
        return authService.login(tenantId, new LoginRequest(email, request.password()));
    }

    /** "Acme Motors Ltd." becomes "acme-motors-ltd". */
    static String toCode(String name) {
        return Normalizer.normalize(name, Normalizer.Form.NFD).toLowerCase(Locale.ROOT)
                .replaceAll("\\p{M}", "").replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
    }
}
