package com.mdtl.appforge.identity.repository;

import com.mdtl.appforge.identity.entity.UserEntity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Runs the real Flyway migrations on H2 (MSSQL mode) and exercises the repository queries. */
@SpringBootTest
@Transactional
class UserRepositoryTest {

    @Autowired
    private UserRepository repository;

    @Autowired
    private RoleRepository roleRepository;

    @Test
    void rolesAreSeeded() {
        assertThat(roleRepository.findAll()).extracting(r -> r.getCode())
                .containsExactlyInAnyOrder("ADMIN", "DEVELOPER", "DESIGNER", "VIEWER");
    }

    @Test
    void searchFiltersByTenantEnabledAndText() {
        repository.save(user("t1", "alice", true));
        repository.save(user("t1", "bob", false));
        repository.save(user("t2", "alina", true));

        assertThat(repository.search("t1", null, null, PageRequest.of(0, 10)).getTotalElements()).isEqualTo(2);
        assertThat(repository.search("t1", false, null, PageRequest.of(0, 10)).getContent())
                .extracting(UserEntity::getUsername).containsExactly("bob");
        assertThat(repository.search("t1", null, "ALI", PageRequest.of(0, 10)).getContent())
                .extracting(UserEntity::getUsername).containsExactly("alice");
    }

    @Test
    void usernameIsUniquePerTenantIgnoringCaseAndRolesPersist() {
        UserEntity u = user("t1", "Carol", true);
        u.setRoles(new HashSet<>(roleRepository.findByCodeIn(List.of("ADMIN", "VIEWER"))));
        UserEntity saved = repository.saveAndFlush(u);

        assertThat(repository.existsByTenantIdAndUsernameIgnoreCase("t1", "carol")).isTrue();
        assertThat(repository.existsByTenantIdAndUsernameIgnoreCase("t2", "carol")).isFalse();
        assertThat(repository.findByIdAndTenantId(saved.getId(), "t1")).get()
                .satisfies(e -> assertThat(e.getRoles()).hasSize(2));
        assertThat(repository.findByIdAndTenantId(saved.getId(), "t2")).isEmpty();
        assertThat(saved.getCreatedAt()).isNotNull();
    }

    private static UserEntity user(String tenant, String username, boolean enabled) {
        UserEntity e = new UserEntity();
        e.setTenantId(tenant);
        e.setUsername(username);
        e.setEmail(username + "@example.com");
        e.setPasswordHash("x");
        e.setEnabled(enabled);
        return e;
    }
}
