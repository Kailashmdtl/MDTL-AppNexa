package com.mdtl.appforge.workflow.constants;

/**
 * What a rule does when its condition is true. SET_FIELD and VALIDATE_FAIL are applied by the rule engine itself;
 * the others are side effects returned as "actionsToRun" (and dispatched when the caller asks for execute=true).
 */
public enum ActionType {
    SET_FIELD, VALIDATE_FAIL, SEND_EMAIL, CALL_WEBHOOK, START_WORKFLOW;

    public boolean isSideEffect() {
        return this != SET_FIELD && this != VALIDATE_FAIL;
    }
}
