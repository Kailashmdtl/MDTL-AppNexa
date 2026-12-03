package com.mdtl.appforge.application.repository;

import com.mdtl.appforge.application.constants.ApplicationStatus;
import com.mdtl.appforge.application.entity.ApplicationEntity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

/** Runs the real Flyway migrations on H2 (MSSQL mode) and exercises the repository queries. */
@SpringBootTest
@Transactional
class ApplicationRepositoryTest {

    @Autowired
    private ApplicationRepository repository;

    @Test
    void searchFiltersByTenantStatusAndText() {
        repository.save(app("t1", "Leave Request", "leave-request", ApplicationStatus.DRAFT));
        repository.save(app("t1", "Asset Tracker", "asset-tracker", ApplicationStatus.PUBLISHED));
        repository.save(app("t2", "Leave Portal", "leave-portal", ApplicationStatus.DRAFT));

        assertThat(repository.search("t1", null, null, null, PageRequest.of(0, 10)).getTotalElements()).isEqualTo(2);
        assertThat(repository.search("t1", ApplicationStatus.PUBLISHED, null, null, PageRequest.of(0, 10))
                .getContent()).extracting(ApplicationEntity::getSlug).containsExactly("asset-tracker");
        assertThat(repository.search("t1", null, null, "LEAVE", PageRequest.of(0, 10))
                .getContent()).extracting(ApplicationEntity::getSlug).containsExactly("leave-request");
    }

    @Test
    void slugUniquenessIsPerTenant() {
        ApplicationEntity saved = repository.save(app("t1", "CRM", "crm", ApplicationStatus.DRAFT));
        assertThat(repository.existsByTenantIdAndSlug("t1", "crm")).isTrue();
        assertThat(repository.existsByTenantIdAndSlug("t2", "crm")).isFalse();
        assertThat(repository.existsByTenantIdAndSlugAndIdNot("t1", "crm", saved.getId())).isFalse();
        assertThat(saved.getCreatedAt()).isNotNull();
    }

    @Test
    void newColumnsHaveDefaultsAndFolderFilterWorks() {
        ApplicationEntity a = app("t1", "A", "a", ApplicationStatus.DRAFT);
        a.setFolder("Finance");
        a.setRequirements("x".repeat(5000));
        repository.save(a);
        ApplicationEntity b = repository.save(app("t1", "B", "b", ApplicationStatus.DRAFT));
        repository.flush();

        assertThat(b.getFolder()).isEqualTo("My applications");
        assertThat(b.getCategory()).isEqualTo("Custom");
        assertThat(repository.search("t1", null, "Finance", null, PageRequest.of(0, 10)).getContent())
                .extracting(ApplicationEntity::getSlug).containsExactly("a");
        assertThat(repository.findById(a.getId()).orElseThrow().getRequirements()).hasSize(5000);
    }

    private static ApplicationEntity app(String tenant, String name, String slug, ApplicationStatus status) {
        ApplicationEntity e = new ApplicationEntity();
        e.setTenantId(tenant);
        e.setName(name);
        e.setSlug(slug);
        e.setStatus(status);
        return e;
    }
}
