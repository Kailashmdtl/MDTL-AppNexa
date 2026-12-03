package com.mdtl.appforge.application.repository;

import com.mdtl.appforge.application.constants.CollaboratorRole;
import com.mdtl.appforge.application.entity.ApplicationCollaboratorEntity;
import com.mdtl.appforge.application.entity.ApplicationCommentEntity;
import com.mdtl.appforge.application.entity.ApplicationEntity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Runs the V4 migration on H2 (MSSQL mode) and exercises comment / collaborator queries. */
@SpringBootTest
@Transactional
class CollaborationRepositoryTest {

    @Autowired
    private ApplicationRepository applications;
    @Autowired
    private ApplicationCommentRepository comments;
    @Autowired
    private ApplicationCollaboratorRepository collaborators;

    @Test
    void commentsAreScopedToTenantAndApplication() {
        Long appId = newApp("c1");
        comments.save(comment("t1", appId, "first"));
        comments.save(comment("t1", appId, "second"));
        comments.save(comment("t2", appId, "other tenant"));

        assertThat(comments.findByTenantIdAndApplicationIdOrderByCreatedAtAscIdAsc("t1", appId))
                .extracting(ApplicationCommentEntity::getText).containsExactly("first", "second");
        Long id = comments.findByTenantIdAndApplicationIdOrderByCreatedAtAscIdAsc("t1", appId).get(0).getId();
        assertThat(comments.findByIdAndTenantIdAndApplicationId(id, "t1", appId)).isPresent();
        assertThat(comments.findByIdAndTenantIdAndApplicationId(id, "t2", appId)).isEmpty();
    }

    @Test
    void collaboratorIsUniquePerApplicationAndUser() {
        Long appId = newApp("c2");
        collaborators.saveAndFlush(collab(appId, "bob"));
        assertThat(collaborators.existsByApplicationIdAndUserId(appId, "bob")).isTrue();
        assertThat(collaborators.findByTenantIdAndApplicationIdOrderByIdAsc("t1", appId)).hasSize(1);
        assertThatThrownBy(() -> collaborators.saveAndFlush(collab(appId, "bob")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private Long newApp(String slug) {
        ApplicationEntity a = new ApplicationEntity();
        a.setTenantId("t1");
        a.setName(slug);
        a.setSlug(slug);
        return applications.saveAndFlush(a).getId();
    }

    private static ApplicationCommentEntity comment(String tenant, Long appId, String text) {
        ApplicationCommentEntity c = new ApplicationCommentEntity();
        c.setTenantId(tenant);
        c.setApplicationId(appId);
        c.setAuthorId("u1");
        c.setAuthorName("alice");
        c.setText(text);
        return c;
    }

    private static ApplicationCollaboratorEntity collab(Long appId, String user) {
        ApplicationCollaboratorEntity c = new ApplicationCollaboratorEntity();
        c.setTenantId("t1");
        c.setApplicationId(appId);
        c.setUserId(user);
        c.setDisplayName(user);
        c.setRole(CollaboratorRole.EDITOR);
        return c;
    }
}
