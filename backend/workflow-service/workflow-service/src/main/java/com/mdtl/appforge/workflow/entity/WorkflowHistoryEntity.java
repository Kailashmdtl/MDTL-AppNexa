package com.mdtl.appforge.workflow.entity;

import com.mdtl.appforge.workflow.constants.Decision;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "workflow_instance_history")
@Getter
@Setter
@NoArgsConstructor
public class WorkflowHistoryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "instance_id", nullable = false)
    private WorkflowInstanceEntity instance;

    @Column(name = "step_name", length = 100)
    private String stepName;

    @Column(nullable = false, length = 64)
    private String actor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Decision decision;

    @Column(length = 2000)
    private String comment;

    @Column(name = "acted_at", nullable = false)
    private Instant actedAt;

    public static WorkflowHistoryEntity of(String step, String actor, Decision decision, String comment) {
        WorkflowHistoryEntity h = new WorkflowHistoryEntity();
        h.setStepName(step);
        h.setActor(actor);
        h.setDecision(decision);
        h.setComment(comment);
        h.setActedAt(Instant.now());
        return h;
    }
}
