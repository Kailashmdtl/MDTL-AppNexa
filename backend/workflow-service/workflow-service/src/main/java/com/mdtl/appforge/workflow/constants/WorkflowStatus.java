package com.mdtl.appforge.workflow.constants;

public enum WorkflowStatus {
    RUNNING, APPROVED, REJECTED, CANCELLED;

    public boolean isFinal() {
        return this != RUNNING;
    }
}
