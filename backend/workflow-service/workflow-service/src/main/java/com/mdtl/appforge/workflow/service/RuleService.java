package com.mdtl.appforge.workflow.service;

import com.mdtl.appforge.workflow.constants.RuleTrigger;
import com.mdtl.appforge.workflow.dto.request.EvaluateRulesRequest;
import com.mdtl.appforge.workflow.dto.request.ExpressionCheckRequest;
import com.mdtl.appforge.workflow.dto.request.RuleRequest;
import com.mdtl.appforge.workflow.dto.response.ExpressionCheckResponse;
import com.mdtl.appforge.workflow.dto.response.PageResponse;
import com.mdtl.appforge.workflow.dto.response.RuleEvaluationResponse;
import com.mdtl.appforge.workflow.dto.response.RuleResponse;
import com.mdtl.appforge.workflow.security.Caller;
import org.springframework.data.domain.Pageable;

public interface RuleService {

    RuleResponse create(String tenantId, RuleRequest request);

    RuleResponse get(String tenantId, Long id);

    PageResponse<RuleResponse> search(String tenantId, Long applicationId, RuleTrigger trigger, String key,
                                      Pageable pageable);

    RuleResponse update(String tenantId, Long id, RuleRequest request);

    RuleResponse setEnabled(String tenantId, Long id, boolean enabled);

    void delete(String tenantId, Long id);

    /** Runs the enabled rules matching application + trigger + key in priority order. */
    RuleEvaluationResponse evaluate(String tenantId, EvaluateRulesRequest request, Caller caller);

    /** Parses and evaluates one expression against sample data (designer "test" button). */
    ExpressionCheckResponse check(ExpressionCheckRequest request, Caller caller);
}
