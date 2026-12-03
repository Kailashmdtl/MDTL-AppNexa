package com.mdtl.appforge.workflow.dto.response;

import com.mdtl.appforge.workflow.dto.request.RuleActionDto;

/** status: PENDING (caller should run it), DISPATCHED, SKIPPED (data invalid) or FAILED. */
public record ActionToRun(Long ruleId, String ruleName, RuleActionDto action, String status, String detail) {

    public static final String PENDING = "PENDING";
    public static final String DISPATCHED = "DISPATCHED";
    public static final String SKIPPED = "SKIPPED";
    public static final String FAILED = "FAILED";

    public ActionToRun withStatus(String newStatus, String newDetail) {
        return new ActionToRun(ruleId, ruleName, action, newStatus, newDetail);
    }
}
