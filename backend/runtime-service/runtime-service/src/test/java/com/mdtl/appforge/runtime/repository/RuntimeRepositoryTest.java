package com.mdtl.appforge.runtime.repository;

import com.mdtl.appforge.runtime.constants.DeploymentEnvironment;
import com.mdtl.appforge.runtime.dto.request.RecordRequest;
import com.mdtl.appforge.runtime.entity.DeploymentEntity;
import com.mdtl.appforge.runtime.service.RecordService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Runs the real Flyway migrations on H2 (MSSQL mode) and exercises the repository queries. */
@SpringBootTest
@Transactional
class RuntimeRepositoryTest {

    @Autowired
    private DeploymentRepository deployments;

    @Autowired
    private RecordService recordService;

    @Test
    void onlyOneActiveDeploymentPerApp() {
        deployments.save(deployment(1, true));
        assertThat(deployments.maxVersion("t1", 5L)).isEqualTo(1);
        deployments.deactivateAll("t1", 5L);
        deployments.save(deployment(2, true));

        assertThat(deployments.findFirstByTenantIdAndAppSlugAndActiveTrueOrderByVersionDesc("t1", "crm"))
                .get().extracting(DeploymentEntity::getVersion).isEqualTo(2);
        assertThat(deployments.findFirstByTenantIdAndAppSlugAndActiveTrueOrderByVersionDesc("t2", "crm")).isEmpty();
        assertThat(deployments.maxVersion("t1", 5L)).isEqualTo(2);
    }

    @Test
    void deploymentDetailsArePersistedWithDefaultEnvironment() {
        DeploymentEntity plain = deployments.saveAndFlush(deployment(1, true));
        DeploymentEntity named = deployment(2, false);
        named.setName("Release 2");
        named.setEnvironment(DeploymentEnvironment.PRODUCTION);
        named.setNotes("n".repeat(1500));
        named = deployments.saveAndFlush(named);

        assertThat(deployments.findById(plain.getId()).orElseThrow().getEnvironment())
                .isEqualTo(DeploymentEnvironment.DEVELOPMENT);
        DeploymentEntity loaded = deployments.findById(named.getId()).orElseThrow();
        assertThat(loaded.getName()).isEqualTo("Release 2");
        assertThat(loaded.getEnvironment()).isEqualTo(DeploymentEnvironment.PRODUCTION);
        assertThat(loaded.getNotes()).hasSize(1500);
    }

    @Test
    void recordsFilterByJsonField() {
        recordService.create("t1", 5L, "leave", new RecordRequest(Map.of("status", "OPEN", "days", 3), null), null);
        recordService.create("t1", 5L, "leave", new RecordRequest(Map.of("status", "CLOSED", "days", 5), null), null);
        recordService.create("t1", 5L, "other", new RecordRequest(Map.of("status", "OPEN"), null), null);

        PageRequest page = PageRequest.of(0, 10);
        assertThat(recordService.search("t1", 5L, "leave", null, null, page).totalElements()).isEqualTo(2);
        assertThat(recordService.search("t1", 5L, "leave", "status", "OPEN", page).content())
                .singleElement().satisfies(r -> assertThat(r.data()).containsEntry("days", 3));
        assertThat(recordService.search("t1", 5L, "leave", "days", "5", page).totalElements()).isEqualTo(1);
        assertThat(recordService.search("t2", 5L, "leave", null, null, page).totalElements()).isZero();
    }

    private static DeploymentEntity deployment(int version, boolean active) {
        DeploymentEntity e = new DeploymentEntity();
        e.setTenantId("t1");
        e.setApplicationId(5L);
        e.setAppSlug("crm");
        e.setVersion(version);
        e.setSnapshot("{}");
        e.setActive(active);
        return e;
    }
}
