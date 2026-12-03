package com.mdtl.appforge.tenant.service.impl;

import com.mdtl.appforge.tenant.client.UserServiceClient;
import com.mdtl.appforge.tenant.constants.MemberRole;
import com.mdtl.appforge.tenant.dto.request.AddMemberRequest;
import com.mdtl.appforge.tenant.dto.request.WorkspaceRequest;
import com.mdtl.appforge.tenant.dto.response.MemberResponse;
import com.mdtl.appforge.tenant.dto.response.PageResponse;
import com.mdtl.appforge.tenant.dto.response.WorkspaceResponse;
import com.mdtl.appforge.tenant.entity.WorkspaceEntity;
import com.mdtl.appforge.tenant.entity.WorkspaceMemberEntity;
import com.mdtl.appforge.tenant.exception.BusinessRuleException;
import com.mdtl.appforge.tenant.exception.DuplicateResourceException;
import com.mdtl.appforge.tenant.exception.ResourceNotFoundException;
import com.mdtl.appforge.tenant.mapper.WorkspaceMapper;
import com.mdtl.appforge.tenant.repository.WorkspaceMemberRepository;
import com.mdtl.appforge.tenant.repository.WorkspaceRepository;
import com.mdtl.appforge.tenant.security.CurrentUser;
import com.mdtl.appforge.tenant.service.TenantService;
import com.mdtl.appforge.tenant.service.WorkspaceService;
import com.mdtl.appforge.tenant.validation.SlugValidator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@Transactional
public class WorkspaceServiceImpl implements WorkspaceService {

    private final WorkspaceRepository repository;
    private final WorkspaceMemberRepository memberRepository;
    private final TenantService tenantService;
    private final WorkspaceMapper mapper;
    private final CurrentUser currentUser;
    private final UserServiceClient userClient;
    private final boolean validateUsers;

    public WorkspaceServiceImpl(WorkspaceRepository repository, WorkspaceMemberRepository memberRepository,
                                TenantService tenantService, WorkspaceMapper mapper, CurrentUser currentUser,
                                UserServiceClient userClient,
                                @Value("${appforge.services.identity.validate-users:false}") boolean validateUsers) {
        this.repository = repository;
        this.memberRepository = memberRepository;
        this.tenantService = tenantService;
        this.mapper = mapper;
        this.currentUser = currentUser;
        this.userClient = userClient;
        this.validateUsers = validateUsers;
    }

    @Override
    public WorkspaceResponse create(String tenantId, WorkspaceRequest request) {
        tenantService.requireActive(tenantId);
        String slug = StringUtils.hasText(request.slug()) ? request.slug() : uniqueSlug(tenantId, request.name());
        if (repository.existsByTenantIdAndSlug(tenantId, slug)) {
            throw new DuplicateResourceException("A workspace with slug '" + slug + "' already exists");
        }
        WorkspaceEntity e = new WorkspaceEntity();
        mapper.apply(e, request);
        e.setTenantId(tenantId);
        e.setSlug(slug);
        e.setCreatedBy(currentUser.id());
        WorkspaceEntity saved = repository.save(e);

        String creator = currentUser.id();
        if (!CurrentUser.SYSTEM.equals(creator)) {
            WorkspaceMemberEntity m = new WorkspaceMemberEntity();
            m.setWorkspaceId(saved.getId());
            m.setUserId(creator);
            m.setRole(MemberRole.ADMIN);
            m.setCreatedBy(creator);
            memberRepository.save(m);
        }
        return mapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public WorkspaceResponse get(String tenantId, Long id) {
        return mapper.toResponse(find(tenantId, id));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<WorkspaceResponse> search(String tenantId, String search, Pageable pageable) {
        String term = StringUtils.hasText(search) ? search.trim() : null;
        return PageResponse.of(repository.search(tenantId, term, pageable), mapper::toResponse);
    }

    @Override
    public WorkspaceResponse update(String tenantId, Long id, WorkspaceRequest request) {
        WorkspaceEntity e = find(tenantId, id);
        if (StringUtils.hasText(request.slug()) && !request.slug().equals(e.getSlug())) {
            if (repository.existsByTenantIdAndSlugAndIdNot(tenantId, request.slug(), id)) {
                throw new DuplicateResourceException("A workspace with slug '" + request.slug() + "' already exists");
            }
            e.setSlug(request.slug());
        }
        mapper.apply(e, request);
        e.setUpdatedBy(currentUser.id());
        return mapper.toResponse(repository.save(e));
    }

    @Override
    public void delete(String tenantId, Long id) {
        WorkspaceEntity e = find(tenantId, id);
        memberRepository.deleteByWorkspaceId(e.getId());
        repository.delete(e);
    }

    @Override
    @Transactional(readOnly = true)
    public List<MemberResponse> listMembers(String tenantId, Long workspaceId) {
        find(tenantId, workspaceId);
        return memberRepository.findByWorkspaceIdOrderByIdAsc(workspaceId).stream().map(mapper::toResponse).toList();
    }

    @Override
    public MemberResponse addMember(String tenantId, Long workspaceId, AddMemberRequest request) {
        find(tenantId, workspaceId);
        tenantService.requireActive(tenantId);
        String userId = request.userId().trim();
        if (memberRepository.existsByWorkspaceIdAndUserId(workspaceId, userId)) {
            throw new DuplicateResourceException("User " + userId + " is already a member of this workspace");
        }
        if (validateUsers && !userClient.userExists(userId)) {
            throw new BusinessRuleException("User does not exist: " + userId);
        }
        WorkspaceMemberEntity m = new WorkspaceMemberEntity();
        m.setWorkspaceId(workspaceId);
        m.setUserId(userId);
        m.setRole(request.role());
        m.setCreatedBy(currentUser.id());
        return mapper.toResponse(memberRepository.save(m));
    }

    @Override
    public MemberResponse changeRole(String tenantId, Long workspaceId, String userId, MemberRole role) {
        WorkspaceMemberEntity m = findMember(tenantId, workspaceId, userId);
        if (m.getRole() == MemberRole.ADMIN && role != MemberRole.ADMIN) {
            requireAnotherAdmin(workspaceId);
        }
        m.setRole(role);
        m.setUpdatedBy(currentUser.id());
        return mapper.toResponse(memberRepository.save(m));
    }

    @Override
    public void removeMember(String tenantId, Long workspaceId, String userId) {
        WorkspaceMemberEntity m = findMember(tenantId, workspaceId, userId);
        if (m.getRole() == MemberRole.ADMIN) {
            requireAnotherAdmin(workspaceId);
        }
        memberRepository.delete(m);
    }

    private void requireAnotherAdmin(Long workspaceId) {
        if (memberRepository.countByWorkspaceIdAndRole(workspaceId, MemberRole.ADMIN) <= 1) {
            throw new BusinessRuleException("A workspace must keep at least one ADMIN");
        }
    }

    private WorkspaceMemberEntity findMember(String tenantId, Long workspaceId, String userId) {
        find(tenantId, workspaceId);
        return memberRepository.findByWorkspaceIdAndUserId(workspaceId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Workspace member", userId));
    }

    private WorkspaceEntity find(String tenantId, Long id) {
        return repository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Workspace", id));
    }

    private String uniqueSlug(String tenantId, String name) {
        String base = SlugValidator.toSlug(name);
        if (base.length() > 140) {
            base = base.substring(0, 140);
        }
        String slug = base;
        for (int i = 2; repository.existsByTenantIdAndSlug(tenantId, slug); i++) {
            slug = base + "-" + i;
        }
        return slug;
    }
}
