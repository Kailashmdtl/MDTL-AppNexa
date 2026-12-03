package com.mdtl.appforge.workflow.entity;

import com.mdtl.appforge.workflow.constants.WorkflowStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "workflow_instances")
@Getter
@Setter
@NoArgsConstructor
public class WorkflowInstanceEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, length = 64)
    private String tenantId;

    @Column(name = "definition_id", nullable = false)
    private Long definitionId;

    @Column(name = "definition_version", nullable = false)
    private int definitionVersion;

    @Column(name = "application_id", nullable = false)
    private Long applicationId;

    @Column(name = "record_ref", nullable = false, length = 200)
    private String recordRef;

    @Column(name = "data_json")
    private String dataJson;

    /** Snapshot of the definition's steps at start time, so editing a definition never breaks running instances. */
    @Column(name = "steps_json", nullable = false)
    private String stepsJson;

    @Column(name = "current_step", length = 100)
    private String currentStep;

    @Column(name = "approver_role", length = 64)
    private String approverRole;

    @Column(name = "approver_user_id", length = 64)
    private String approverUserId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private WorkflowStatus status = WorkflowStatus.RUNNING;

    @Column(name = "started_by", length = 64, updatable = false)
    private String startedBy;

    @Column(name = "started_at", nullable = false, updatable = false)
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @Version
    @Column(name = "row_version", nullable = false)
    private long rowVersion;

    @OneToMany(mappedBy = "instance", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<WorkflowHistoryEntity> history = new ArrayList<>();

    public void addHistory(WorkflowHistoryEntity h) {
        h.setInstance(this);
        history.add(h);
    }

    @PrePersist
    void onCreate() {
        startedAt = Instant.now();
        updatedAt = startedAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }
}
