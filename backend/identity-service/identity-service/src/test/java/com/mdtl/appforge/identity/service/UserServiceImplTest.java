package com.mdtl.appforge.identity.service;

import com.mdtl.appforge.identity.dto.request.CreateUserRequest;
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
import com.mdtl.appforge.identity.service.impl.UserServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.*;

class UserServiceImplTest {

    private UserRepository repository;
    private RoleRepository roleRepository;
    private PasswordEncoder encoder;
    private UserServiceImpl service;

    @BeforeEach
    void setUp() {
        repository = mock(UserRepository.class);
        roleRepository = mock(RoleRepository.class);
        CurrentUser currentUser = mock(CurrentUser.class);
        when(currentUser.id()).thenReturn("1");
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        encoder = new BCryptPasswordEncoder(4);
        service = new UserServiceImpl(repository, roleRepository, new UserMapper(), encoder, currentUser);
    }

    @Test
    void createHashesPasswordAndDefaultsToViewer() {
        when(roleRepository.findByCodeIn(Set.of("VIEWER"))).thenReturn(List.of(role("VIEWER")));
        when(roleRepository.findByCodeIn(anyCollection())).thenReturn(List.of(role("VIEWER")));

        UserResponse r = service.create("t1", new CreateUserRequest("jane", "j@x.com", null, "abcdefg1", null));

        assertThat(r.roles()).containsExactly("VIEWER");
        assertThat(r.displayName()).isEqualTo("jane");
        verify(repository).save(argThat(e -> e.getPasswordHash() != null
                && !e.getPasswordHash().equals("abcdefg1") && encoder.matches("abcdefg1", e.getPasswordHash())));
    }

    @Test
    void createRejectsDuplicateUsername() {
        when(repository.existsByTenantIdAndUsernameIgnoreCase("t1", "jane")).thenReturn(true);
        assertThatThrownBy(() -> service.create("t1", new CreateUserRequest("jane", null, null, "abcdefg1", null)))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void createRejectsUnknownRole() {
        when(roleRepository.findByCodeIn(anyCollection())).thenReturn(List.of(role("ADMIN")));
        assertThatThrownBy(() -> service.create("t1",
                new CreateUserRequest("jane", null, null, "abcdefg1", Set.of("admin", "BOSS"))))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("BOSS");
    }

    @Test
    void weakPasswordIsRejected() {
        assertThatThrownBy(() -> service.create("t1", new CreateUserRequest("jane", null, null, "onlyletters", null)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void cannotDisableYourself() {
        when(repository.findByIdAndTenantId(1L, "t1")).thenReturn(Optional.of(user(1L)));
        assertThatThrownBy(() -> service.setEnabled("t1", 1L, false)).isInstanceOf(BusinessRuleException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void otherTenantSeesNotFound() {
        when(repository.findByIdAndTenantId(5L, "t2")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.get("t2", 5L)).isInstanceOf(ResourceNotFoundException.class);
    }

    private static RoleEntity role(String code) {
        RoleEntity r = new RoleEntity();
        r.setCode(code);
        return r;
    }

    private static UserEntity user(Long id) {
        UserEntity e = new UserEntity();
        e.setId(id);
        e.setTenantId("t1");
        e.setUsername("u" + id);
        e.setPasswordHash("x");
        return e;
    }
}
