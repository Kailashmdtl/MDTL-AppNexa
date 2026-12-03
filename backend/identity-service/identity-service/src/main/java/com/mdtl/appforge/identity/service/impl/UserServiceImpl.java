package com.mdtl.appforge.identity.service.impl;

import com.mdtl.appforge.identity.dto.request.CreateUserRequest;
import com.mdtl.appforge.identity.dto.request.UpdateUserRequest;
import com.mdtl.appforge.identity.dto.response.PageResponse;
import com.mdtl.appforge.identity.dto.response.RoleResponse;
import com.mdtl.appforge.identity.dto.response.UserResponse;
import com.mdtl.appforge.identity.entity.RoleEntity;
import com.mdtl.appforge.identity.entity.UserEntity;
import com.mdtl.appforge.identity.exception.BusinessRuleException;
import com.mdtl.appforge.identity.exception.DuplicateResourceException;
import com.mdtl.appforge.identity.exception.ResourceNotFoundException;
import com.mdtl.appforge.identity.mapper.UserMapper;
import com.mdtl.appforge.identity.repository.RoleRepository;
import com.mdtl.appforge.identity.repository.UserRepository;
import com.mdtl.appforge.identity.security.CurrentUser;
import com.mdtl.appforge.identity.service.UserService;
import com.mdtl.appforge.identity.validation.PasswordValidator;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class UserServiceImpl implements UserService {

    private final UserRepository repository;
    private final RoleRepository roleRepository;
    private final UserMapper mapper;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUser currentUser;

    public UserServiceImpl(UserRepository repository, RoleRepository roleRepository, UserMapper mapper,
                           PasswordEncoder passwordEncoder, CurrentUser currentUser) {
        this.repository = repository;
        this.roleRepository = roleRepository;
        this.mapper = mapper;
        this.passwordEncoder = passwordEncoder;
        this.currentUser = currentUser;
    }

    @Override
    public UserResponse create(String tenantId, CreateUserRequest request) {
        String username = request.username().trim();
        if (repository.existsByTenantIdAndUsernameIgnoreCase(tenantId, username)) {
            throw new DuplicateResourceException("A user with username '" + username + "' already exists");
        }
        requireStrong(request.password());
        UserEntity e = new UserEntity();
        e.setTenantId(tenantId);
        e.setUsername(username);
        e.setEmail(request.email());
        e.setDisplayName(StringUtils.hasText(request.displayName()) ? request.displayName().trim() : username);
        e.setPasswordHash(passwordEncoder.encode(request.password()));
        e.setEnabled(true);
        e.setRoles(resolveRoles(request.roles() == null || request.roles().isEmpty()
                ? Set.of("VIEWER") : request.roles()));
        e.setCreatedBy(currentUser.id());
        return mapper.toResponse(repository.save(e));
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse get(String tenantId, Long id) {
        return mapper.toResponse(find(tenantId, id));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<UserResponse> search(String tenantId, Boolean enabled, String search, Pageable pageable) {
        String term = StringUtils.hasText(search) ? search.trim() : null;
        return PageResponse.of(repository.search(tenantId, enabled, term, pageable), mapper::toResponse);
    }

    @Override
    public UserResponse update(String tenantId, Long id, UpdateUserRequest request) {
        UserEntity e = find(tenantId, id);
        e.setEmail(request.email());
        if (StringUtils.hasText(request.displayName())) {
            e.setDisplayName(request.displayName().trim());
        }
        e.setUpdatedBy(currentUser.id());
        return mapper.toResponse(repository.save(e));
    }

    @Override
    public UserResponse setEnabled(String tenantId, Long id, boolean enabled) {
        UserEntity e = find(tenantId, id);
        if (!enabled && String.valueOf(id).equals(currentUser.id())) {
            throw new BusinessRuleException("You cannot disable your own account");
        }
        e.setEnabled(enabled);
        e.setUpdatedBy(currentUser.id());
        return mapper.toResponse(repository.save(e));
    }

    @Override
    public UserResponse assignRoles(String tenantId, Long id, Set<String> roles) {
        UserEntity e = find(tenantId, id);
        e.setRoles(resolveRoles(roles));
        e.setUpdatedBy(currentUser.id());
        return mapper.toResponse(repository.save(e));
    }

    @Override
    public void resetPassword(String tenantId, Long id, String newPassword) {
        requireStrong(newPassword);
        UserEntity e = find(tenantId, id);
        e.setPasswordHash(passwordEncoder.encode(newPassword));
        e.setUpdatedBy(currentUser.id());
        repository.save(e);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RoleResponse> roles() {
        return roleRepository.findAll(Sort.by("id")).stream().map(mapper::toResponse).toList();
    }

    private Set<RoleEntity> resolveRoles(Set<String> codes) {
        Set<String> wanted = codes.stream().filter(StringUtils::hasText)
                .map(c -> c.trim().toUpperCase(Locale.ROOT)).collect(Collectors.toCollection(TreeSet::new));
        List<RoleEntity> found = roleRepository.findByCodeIn(wanted);
        if (found.size() != wanted.size()) {
            Set<String> known = found.stream().map(RoleEntity::getCode).collect(Collectors.toSet());
            wanted.removeAll(known);
            throw new BusinessRuleException("Unknown role(s): " + String.join(", ", wanted));
        }
        return new HashSet<>(found);
    }

    private static void requireStrong(String password) {
        if (!PasswordValidator.isStrong(password)) {
            throw new BusinessRuleException("Password must be at least 8 characters and contain a letter and a digit");
        }
    }

    private UserEntity find(String tenantId, Long id) {
        return repository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("User", id));
    }
}
