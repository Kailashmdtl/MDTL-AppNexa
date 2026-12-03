package com.mdtl.appforge.workflow.service.impl;

import com.mdtl.appforge.workflow.client.IntegrationServiceClient;
import com.mdtl.appforge.workflow.constants.ActionType;
import com.mdtl.appforge.workflow.constants.RuleTrigger;
import com.mdtl.appforge.workflow.dto.request.EvaluateRulesRequest;
import com.mdtl.appforge.workflow.dto.request.ExpressionCheckRequest;
import com.mdtl.appforge.workflow.dto.request.RuleActionDto;
import com.mdtl.appforge.workflow.dto.request.RuleRequest;
import com.mdtl.appforge.workflow.dto.request.StartWorkflowRequest;
import com.mdtl.appforge.workflow.dto.response.ActionToRun;
import com.mdtl.appforge.workflow.dto.response.ExpressionCheckResponse;
import com.mdtl.appforge.workflow.dto.response.PageResponse;
import com.mdtl.appforge.workflow.dto.response.RuleError;
import com.mdtl.appforge.workflow.dto.response.RuleEvaluationResponse;
import com.mdtl.appforge.workflow.dto.response.RuleResponse;
import com.mdtl.appforge.workflow.entity.RuleEntity;
import com.mdtl.appforge.workflow.exception.BusinessRuleException;
import com.mdtl.appforge.workflow.exception.ResourceNotFoundException;
import com.mdtl.appforge.workflow.expression.ExpressionEvaluator;
import com.mdtl.appforge.workflow.expression.ExpressionException;
import com.mdtl.appforge.workflow.mapper.JsonSupport;
import com.mdtl.appforge.workflow.mapper.RuleMapper;
import com.mdtl.appforge.workflow.repository.RuleRepository;
import com.mdtl.appforge.workflow.security.Caller;
import com.mdtl.appforge.workflow.security.CurrentUser;
import com.mdtl.appforge.workflow.service.RuleService;
import com.mdtl.appforge.workflow.service.WorkflowInstanceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class RuleServiceImpl implements RuleService {

    private static final Logger log = LoggerFactory.getLogger(RuleServiceImpl.class);

    private final RuleRepository repository;
    private final RuleMapper mapper;
    private final ExpressionEvaluator evaluator;
    private final CurrentUser currentUser;
    private final IntegrationServiceClient integrationClient;
    private final WorkflowInstanceService workflowService;

    public RuleServiceImpl(RuleRepository repository, RuleMapper mapper, ExpressionEvaluator evaluator,
                           CurrentUser currentUser, IntegrationServiceClient integrationClient,
                           WorkflowInstanceService workflowService) {
        this.repository = repository;
        this.mapper = mapper;
        this.evaluator = evaluator;
        this.currentUser = currentUser;
        this.integrationClient = integrationClient;
        this.workflowService = workflowService;
    }

    @Override
    public RuleResponse create(String tenantId, RuleRequest request) {
        checkActions(request.actions());
        RuleEntity e = mapper.toEntity(request);
        e.setTenantId(tenantId);
        e.setCreatedBy(currentUser.id());
        return mapper.toResponse(repository.save(e));
    }

    @Override
    @Transactional(readOnly = true)
    public RuleResponse get(String tenantId, Long id) {
        return mapper.toResponse(find(tenantId, id));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<RuleResponse> search(String tenantId, Long applicationId, RuleTrigger trigger, String key,
                                             Pageable pageable) {
        String k = StringUtils.hasText(key) ? key.trim() : null;
        return PageResponse.of(repository.search(tenantId, applicationId, trigger, k, pageable), mapper::toResponse);
    }

    @Override
    public RuleResponse update(String tenantId, Long id, RuleRequest request) {
        checkActions(request.actions());
        RuleEntity e = find(tenantId, id);
        mapper.update(e, request);
        e.setUpdatedBy(currentUser.id());
        return mapper.toResponse(repository.save(e));
    }

    @Override
    public RuleResponse setEnabled(String tenantId, Long id, boolean enabled) {
        RuleEntity e = find(tenantId, id);
        e.setEnabled(enabled);
        e.setUpdatedBy(currentUser.id());
        return mapper.toResponse(repository.save(e));
    }

    @Override
    public void delete(String tenantId, Long id) {
        repository.delete(find(tenantId, id));
    }

    @Override
    public RuleEvaluationResponse evaluate(String tenantId, EvaluateRulesRequest request, Caller caller) {
        List<RuleEntity> rules = repository
                .findByTenantIdAndApplicationIdAndTriggerAndEntityKeyAndEnabledTrueOrderByPriorityAscIdAsc(
                        tenantId, request.applicationId(), request.trigger(), request.key().trim());

        Map<String, Object> data = JsonSupport.copy(request.data());
        List<RuleError> errors = new ArrayList<>();
        List<ActionToRun> actions = new ArrayList<>();
        List<Long> matched = new ArrayList<>();

        for (RuleEntity rule : rules) {
            Map<String, Object> ctx = context(data, caller);
            boolean fires;
            try {
                fires = evaluator.test(rule.getCondition(), ctx);
            } catch (ExpressionException ex) {
                errors.add(new RuleError(rule.getId(), rule.getName(), null,
                        "Rule condition could not be evaluated: " + ex.getMessage()));
                continue;
            }
            if (!fires) {
                continue;
            }
            matched.add(rule.getId());
            for (RuleActionDto action : JsonSupport.actions(rule.getActionsJson())) {
                apply(rule, action, data, ctx, caller, errors, actions);
            }
        }

        boolean valid = errors.isEmpty();
        boolean execute = Boolean.TRUE.equals(request.execute());
        List<ActionToRun> result = new ArrayList<>(actions.size());
        for (ActionToRun a : actions) {
            if (!valid) {
                result.add(a.withStatus(ActionToRun.SKIPPED, "Data is not valid"));
            } else if (execute) {
                result.add(dispatch(tenantId, request.applicationId(), a, data, caller));
            } else {
                result.add(a);
            }
        }
        return new RuleEvaluationResponse(valid, errors, data, result, matched);
    }

    @Override
    @Transactional(readOnly = true)
    public ExpressionCheckResponse check(ExpressionCheckRequest request, Caller caller) {
        try {
            Object result = evaluator.evaluate(request.expression(),
                    context(JsonSupport.copy(request.data()), caller));
            return new ExpressionCheckResponse(true, result, null);
        } catch (ExpressionException ex) {
            return new ExpressionCheckResponse(false, null, ex.getMessage());
        }
    }

    // ------------------------------------------------------------------ engine helpers

    private void apply(RuleEntity rule, RuleActionDto action, Map<String, Object> data, Map<String, Object> ctx,
                       Caller caller, List<RuleError> errors, List<ActionToRun> actions) {
        switch (action.type()) {
            case SET_FIELD -> {
                Object value = action.value();
                Object expr = action.params() == null ? null : action.params().get("expression");
                if (expr instanceof String s && StringUtils.hasText(s)) {
                    try {
                        value = evaluator.evaluate(s, ctx);
                    } catch (ExpressionException ex) {
                        errors.add(new RuleError(rule.getId(), rule.getName(), action.field(),
                                "SET_FIELD expression failed: " + ex.getMessage()));
                        return;
                    }
                }
                setPath(data, action.field(), value);
            }
            case VALIDATE_FAIL -> errors.add(new RuleError(rule.getId(), rule.getName(), action.field(),
                    StringUtils.hasText(action.message()) ? action.message() : "Validation failed: " + rule.getName()));
            default -> actions.add(new ActionToRun(rule.getId(), rule.getName(), action, ActionToRun.PENDING, null));
        }
    }

    private ActionToRun dispatch(String tenantId, Long applicationId, ActionToRun a, Map<String, Object> data, Caller caller) {
        RuleActionDto action = a.action();
        Map<String, Object> params = action.params() == null ? new LinkedHashMap<>()
                : new LinkedHashMap<>(action.params());
        try {
            switch (action.type()) {
                case SEND_EMAIL -> {
                    List<String> to = recipients(params.get("to"));
                    if (to.isEmpty()) {
                        return a.withStatus(ActionToRun.FAILED, "SEND_EMAIL needs params.to");
                    }
                    Map<String, Object> variables = new LinkedHashMap<>(data);
                    if (params.get("variables") instanceof Map<?, ?> extra) {
                        extra.forEach((k, v) -> variables.put(String.valueOf(k), v));
                    }
                    Map<String, Object> email = new LinkedHashMap<>();
                    email.put("templateId", toLong(params.get("templateId")));
                    email.put("subject", params.get("subject"));
                    email.put("body", params.get("body"));
                    email.put("to", to);
                    email.put("variables", variables);
                    integrationClient.sendEmail(tenantId, email);
                    return a.withStatus(ActionToRun.DISPATCHED, null);
                }
                case CALL_WEBHOOK -> {
                    Object ev = params.get("event");
                    String event = ev instanceof String s && StringUtils.hasText(s) ? s.trim() : "rule." + a.ruleId();
                    Map<String, Object> payload = new LinkedHashMap<>();
                    payload.put("ruleId", a.ruleId());
                    payload.put("ruleName", a.ruleName());
                    payload.put("data", data);
                    payload.put("config", params);
                    Map<String, Object> body = new LinkedHashMap<>();
                    body.put("applicationId", applicationId);
                    body.put("event", event);
                    body.put("payload", payload);
                    integrationClient.publishEvent(tenantId, body);
                    return a.withStatus(ActionToRun.DISPATCHED, "event=" + event);
                }
                case START_WORKFLOW -> {
                    Long definitionId = toLong(params.get("definitionId"));
                    Object ref = params.get("recordRef");
                    if (ref == null && params.get("recordRefField") instanceof String f) {
                        ref = data.get(f);
                    }
                    if (definitionId == null || ref == null) {
                        return a.withStatus(ActionToRun.FAILED, "START_WORKFLOW needs params definitionId and recordRef");
                    }
                    Long instanceId = workflowService.start(tenantId,
                            new StartWorkflowRequest(definitionId, String.valueOf(ref), data), caller).id();
                    return a.withStatus(ActionToRun.DISPATCHED, "instanceId=" + instanceId);
                }
                default -> {
                    return a;
                }
            }
        } catch (RuntimeException ex) {
            log.warn("Rule {} action {} failed: {}", a.ruleId(), action.type(), ex.getMessage());
            return a.withStatus(ActionToRun.FAILED, ex.getMessage());
        }
    }

    /** Evaluation context = the record data plus "user" (id, roles, role) unless the data already has "user". */
    static Map<String, Object> context(Map<String, Object> data, Caller caller) {
        Map<String, Object> ctx = new LinkedHashMap<>(data);
        if (caller != null && !ctx.containsKey("user")) {
            Map<String, Object> user = new LinkedHashMap<>();
            user.put("id", caller.userId());
            user.put("roles", List.copyOf(caller.roles()));
            user.put("role", caller.roles().isEmpty() ? null : caller.roles().iterator().next());
            ctx.put("user", user);
        }
        return ctx;
    }

    @SuppressWarnings("unchecked")
    static void setPath(Map<String, Object> data, String path, Object value) {
        String[] parts = path.split("\\.");
        Map<String, Object> current = data;
        for (int i = 0; i < parts.length - 1; i++) {
            Object next = current.get(parts[i]);
            if (!(next instanceof Map)) {
                next = new LinkedHashMap<String, Object>();
                current.put(parts[i], next);
            }
            current = (Map<String, Object>) next;
        }
        current.put(parts[parts.length - 1], value);
    }

    /** params.to may be a list or a comma-separated string. */
    static List<String> recipients(Object to) {
        List<String> out = new ArrayList<>();
        if (to instanceof Iterable<?> it) {
            it.forEach(o -> {
                if (o != null && StringUtils.hasText(o.toString())) {
                    out.add(o.toString().trim());
                }
            });
        } else if (to instanceof String s) {
            for (String part : s.split(",")) {
                if (StringUtils.hasText(part)) {
                    out.add(part.trim());
                }
            }
        }
        return out;
    }

    private static Long toLong(Object v) {
        if (v instanceof Number n) {
            return n.longValue();
        }
        if (v instanceof String s && s.matches("\\d{1,18}")) {
            return Long.parseLong(s);
        }
        return null;
    }

    private void checkActions(List<RuleActionDto> actions) {
        for (RuleActionDto a : actions) {
            if (a.type() == ActionType.SET_FIELD && !StringUtils.hasText(a.field())) {
                throw new BusinessRuleException("SET_FIELD action needs a field");
            }
            if (a.type() == ActionType.VALIDATE_FAIL && !StringUtils.hasText(a.message())) {
                throw new BusinessRuleException("VALIDATE_FAIL action needs a message");
            }
            if (a.type() == ActionType.SET_FIELD && a.params() != null
                    && a.params().get("expression") instanceof String s) {
                evaluator.validate(s);
            }
            if (a.type() == ActionType.START_WORKFLOW
                    && (a.params() == null || a.params().get("definitionId") == null)) {
                throw new BusinessRuleException("START_WORKFLOW action needs params.definitionId");
            }
        }
    }

    private RuleEntity find(String tenantId, Long id) {
        return repository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Rule", id));
    }
}
