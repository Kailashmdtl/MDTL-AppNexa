package com.mdtl.appforge.workflow.repository;

import com.mdtl.appforge.workflow.constants.Decision;
import com.mdtl.appforge.workflow.constants.RuleTrigger;
import com.mdtl.appforge.workflow.constants.WorkflowStatus;
import com.mdtl.appforge.workflow.entity.RuleEntity;
import com.mdtl.appforge.workflow.entity.WorkflowDefinitionEntity;
import com.mdtl.appforge.workflow.entity.WorkflowHistoryEntity;
import com.mdtl.appforge.workflow.entity.WorkflowInstanceEntity;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** Runs the real Flyway migrations on H2 (MSSQL mode) and exercises the repository queries. */
@SpringBootTest
@Transactional
class WorkflowRepositoryTest {

    @Autowired
    private RuleRepository rules;
    @Autowired
    private WorkflowDefinitionRepository definitions;
    @Autowired
    private WorkflowInstanceRepository instances;
    @Autowired
    private EntityManager em;

    @Test
    void enabledRulesComeBackInPriorityOrder() {
        rules.save(rule("t1", "late", 200, true, RuleTrigger.ON_SUBMIT));
        rules.save(rule("t1", "early", 10, true, RuleTrigger.ON_SUBMIT));
        rules.save(rule("t1", "off", 1, false, RuleTrigger.ON_SUBMIT));
        rules.save(rule("t1", "other", 1, true, RuleTrigger.ON_CREATE));
        rules.save(rule("t2", "foreign", 1, true, RuleTrigger.ON_SUBMIT));

        assertThat(rules.findByTenantIdAndApplicationIdAndTriggerAndEntityKeyAndEnabledTrueOrderByPriorityAscIdAsc(
                "t1", 1L, RuleTrigger.ON_SUBMIT, "leave")).extracting(RuleEntity::getName)
                .containsExactly("early", "late");
        assertThat(rules.search("t1", 1L, null, null, PageRequest.of(0, 10)).getTotalElements()).isEqualTo(4);
        assertThat(rules.search("t1", null, RuleTrigger.ON_CREATE, "leave", PageRequest.of(0, 10))
                .getContent()).extracting(RuleEntity::getName).containsExactly("other");
    }

    @Test
    void instancesWithHistoryAndPendingTasks() {
        WorkflowDefinitionEntity d = new WorkflowDefinitionEntity();
        d.setTenantId("t1");
        d.setApplicationId(1L);
        d.setName("Leave");
        d.setStepsJson("[]");
        d = definitions.save(d);

        WorkflowInstanceEntity byRole = instance(d, "r1", "MANAGER", null);
        byRole.addHistory(WorkflowHistoryEntity.of(null, "emp1", Decision.STARTED, null));
        instances.save(byRole);
        instances.save(instance(d, "r2", null, "u9"));
        WorkflowInstanceEntity done = instance(d, "r3", "MANAGER", null);
        done.setStatus(WorkflowStatus.APPROVED);
        instances.save(done);
        em.flush();
        em.clear();

        assertThat(instances.findPendingFor("t1", "u9", Set.of("MANAGER"), PageRequest.of(0, 10)).getContent())
                .extracting(WorkflowInstanceEntity::getRecordRef).containsExactlyInAnyOrder("r1", "r2");
        assertThat(instances.findPendingFor("t1", "nobody", Set.of("__no_role__"), PageRequest.of(0, 10))
                .getTotalElements()).isZero();
        assertThat(instances.findPendingFor("t2", "u9", Set.of("MANAGER"), PageRequest.of(0, 10))
                .getTotalElements()).isZero();

        WorkflowInstanceEntity reloaded = instances.findByIdAndTenantId(byRole.getId(), "t1").orElseThrow();
        assertThat(reloaded.getHistory()).hasSize(1);
        assertThat(reloaded.getHistory().get(0).getDecision()).isEqualTo(Decision.STARTED);
        assertThat(instances.search("t1", WorkflowStatus.RUNNING, d.getId(), null, PageRequest.of(0, 10))
                .getTotalElements()).isEqualTo(2);
        assertThat(instances.existsByDefinitionId(d.getId())).isTrue();
        assertThat(definitions.search("t1", 1L, true, PageRequest.of(0, 10)).getTotalElements()).isEqualTo(1);
    }

    private static RuleEntity rule(String tenant, String name, int priority, boolean enabled, RuleTrigger t) {
        RuleEntity r = new RuleEntity();
        r.setTenantId(tenant);
        r.setApplicationId(1L);
        r.setName(name);
        r.setTrigger(t);
        r.setEntityKey("leave");
        r.setActionsJson("[]");
        r.setPriority(priority);
        r.setEnabled(enabled);
        return r;
    }

    private static WorkflowInstanceEntity instance(WorkflowDefinitionEntity d, String ref, String role, String user) {
        WorkflowInstanceEntity i = new WorkflowInstanceEntity();
        i.setTenantId("t1");
        i.setDefinitionId(d.getId());
        i.setDefinitionVersion(1);
        i.setApplicationId(1L);
        i.setRecordRef(ref);
        i.setStepsJson("[]");
        i.setCurrentStep("s");
        i.setApproverRole(role);
        i.setApproverUserId(user);
        return i;
    }
}
