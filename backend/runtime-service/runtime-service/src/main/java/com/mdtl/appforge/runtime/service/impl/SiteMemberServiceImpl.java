package com.mdtl.appforge.runtime.service.impl;

import com.mdtl.appforge.runtime.constants.CmsEnums.MemberStatus;
import com.mdtl.appforge.runtime.dto.request.MemberRequests;
import com.mdtl.appforge.runtime.dto.response.MemberAuthResponse;
import com.mdtl.appforge.runtime.dto.response.MemberResponse;
import com.mdtl.appforge.runtime.dto.response.PageResponse;
import com.mdtl.appforge.runtime.entity.DeploymentEntity;
import com.mdtl.appforge.runtime.entity.SiteMemberEntity;
import com.mdtl.appforge.runtime.exception.DuplicateResourceException;
import com.mdtl.appforge.runtime.exception.PublicAccessException;
import com.mdtl.appforge.runtime.exception.ResourceNotFoundException;
import com.mdtl.appforge.runtime.mapper.CmsMapper;
import com.mdtl.appforge.runtime.repository.SiteMemberRepository;
import com.mdtl.appforge.runtime.security.MemberTokenService;
import com.mdtl.appforge.runtime.security.MemberTokenService.MemberPrincipal;
import com.mdtl.appforge.runtime.security.RateLimiter;
import com.mdtl.appforge.runtime.service.SiteMemberService;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.List;
import java.util.Locale;

@Service
@Transactional
public class SiteMemberServiceImpl implements SiteMemberService {

    static final List<String> DEFAULT_ROLES = List.of("MEMBER");

    private final SiteMemberRepository repository;
    private final SiteResolver siteResolver;
    private final MemberTokenService tokenService;
    private final PasswordEncoder passwordEncoder;
    private final RateLimiter rateLimiter;
    private final CmsMapper mapper;
    /** Compared against when the email is unknown, so both cases cost one BCrypt check. */
    private final String dummyHash;

    public SiteMemberServiceImpl(SiteMemberRepository repository, SiteResolver siteResolver,
                                 MemberTokenService tokenService, PasswordEncoder passwordEncoder,
                                 RateLimiter rateLimiter, CmsMapper mapper) {
        this.repository = repository;
        this.siteResolver = siteResolver;
        this.tokenService = tokenService;
        this.passwordEncoder = passwordEncoder;
        this.rateLimiter = rateLimiter;
        this.mapper = mapper;
        this.dummyHash = passwordEncoder.encode("not-a-real-password-" + System.nanoTime());
    }

    @Override
    public MemberAuthResponse signup(String tenantId, String slug, MemberRequests.Signup r, String clientIp) {
        rateLimiter.check("signup:" + clientIp);
        DeploymentEntity site = siteResolver.active(tenantId, slug);
        String email = normalize(r.email());
        if (repository.existsByTenantIdAndAppIdAndEmail(tenantId, site.getApplicationId(), email)) {
            throw new DuplicateResourceException("A member with this email already exists");
        }
        SiteMemberEntity m = new SiteMemberEntity();
        m.setTenantId(tenantId);
        m.setAppId(site.getApplicationId());
        m.setEmail(email);
        m.setPasswordHash(passwordEncoder.encode(r.password()));
        m.setDisplayName(StringUtils.hasText(r.displayName()) ? r.displayName().trim() : null);
        m.setStatus(MemberStatus.ACTIVE.name());
        m.setRolesJson(mapper.toJson(DEFAULT_ROLES));
        m.setLastLoginAt(Instant.now());
        return auth(repository.save(m));
    }

    @Override
    public MemberAuthResponse login(String tenantId, String slug, MemberRequests.Login r, String clientIp) {
        rateLimiter.check("login:" + clientIp);
        DeploymentEntity site = siteResolver.active(tenantId, slug);
        SiteMemberEntity m = repository.findByTenantIdAndAppIdAndEmail(tenantId, site.getApplicationId(),
                normalize(r.email())).orElse(null);
        boolean ok = passwordEncoder.matches(r.password(), m == null ? dummyHash : m.getPasswordHash());
        if (m == null || !ok) {
            throw PublicAccessException.unauthorized("Invalid email or password");
        }
        requireActive(m);
        m.setLastLoginAt(Instant.now());
        return auth(repository.save(m));
    }

    @Override
    @Transactional(readOnly = true)
    public MemberResponse me(String tenantId, String slug, String authorization) {
        DeploymentEntity site = siteResolver.active(tenantId, slug);
        MemberPrincipal p = requireActiveMember(tenantId, site.getApplicationId(), authorization);
        return mapper.toResponse(find(tenantId, site.getApplicationId(), p.memberId()));
    }

    @Override
    @Transactional(readOnly = true)
    public MemberPrincipal requireActiveMember(String tenantId, Long appId, String authorization) {
        String token = MemberTokenService.bearer(authorization);
        if (token == null) {
            throw PublicAccessException.unauthorized("Member login required");
        }
        MemberPrincipal p = tokenService.verify(token, appId, tenantId);
        SiteMemberEntity m = repository.findByIdAndTenantIdAndAppId(p.memberId(), tenantId, appId)
                .orElseThrow(() -> PublicAccessException.unauthorized("Member no longer exists"));
        requireActive(m);
        return p;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<MemberResponse> list(String tenantId, Long appId, String search, Pageable pageable) {
        String pattern = StringUtils.hasText(search)
                ? "%" + search.trim().toLowerCase(Locale.ROOT).replace("%", "").replace("_", "") + "%" : null;
        return PageResponse.of(repository.search(tenantId, appId, pattern, pageable), mapper::toResponse);
    }

    @Override
    public MemberResponse changeStatus(String tenantId, Long appId, Long memberId,
                                       MemberRequests.StatusChange r) {
        SiteMemberEntity m = find(tenantId, appId, memberId);
        m.setStatus(r.status().name());
        return mapper.toResponse(repository.saveAndFlush(m));
    }

    private MemberAuthResponse auth(SiteMemberEntity m) {
        MemberResponse member = mapper.toResponse(m);
        MemberTokenService.Issued t = tokenService.issue(m.getId(), m.getAppId(), m.getTenantId(), m.getEmail(),
                member.roles());
        return new MemberAuthResponse(t.token(), "Bearer", t.expiresAt(), member);
    }

    private static void requireActive(SiteMemberEntity m) {
        if (!MemberStatus.ACTIVE.name().equals(m.getStatus())) {
            throw PublicAccessException.forbidden("Member account is " + m.getStatus().toLowerCase(Locale.ROOT));
        }
    }

    private SiteMemberEntity find(String tenantId, Long appId, Long id) {
        return repository.findByIdAndTenantIdAndAppId(id, tenantId, appId)
                .orElseThrow(() -> new ResourceNotFoundException("Member", id));
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
