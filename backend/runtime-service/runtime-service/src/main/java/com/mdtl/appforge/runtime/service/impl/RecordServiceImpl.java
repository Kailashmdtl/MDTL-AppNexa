package com.mdtl.appforge.runtime.service.impl;

import com.mdtl.appforge.runtime.client.WorkflowClient;
import com.mdtl.appforge.runtime.constants.RuleTrigger;
import com.mdtl.appforge.runtime.dto.request.RecordRequest;
import com.mdtl.appforge.runtime.dto.response.PageResponse;
import com.mdtl.appforge.runtime.dto.response.RecordResponse;
import com.mdtl.appforge.runtime.dto.response.RuleEvaluationResult;
import com.mdtl.appforge.runtime.entity.RecordEntity;
import com.mdtl.appforge.runtime.exception.BusinessRuleException;
import com.mdtl.appforge.runtime.exception.ResourceNotFoundException;
import com.mdtl.appforge.runtime.exception.RuleValidationException;
import com.mdtl.appforge.runtime.exception.RecordValidationException;
import com.mdtl.appforge.runtime.dto.response.CollectionResponse;
import com.mdtl.appforge.runtime.service.CollectionService;
import com.mdtl.appforge.runtime.validation.RecordDataValidator;
import org.springframework.data.domain.PageRequest;
import java.util.Optional;
import com.mdtl.appforge.runtime.mapper.RuntimeMapper;
import com.mdtl.appforge.runtime.repository.RecordRepository;
import com.mdtl.appforge.runtime.security.CurrentUser;
import com.mdtl.appforge.runtime.service.RecordService;
import com.mdtl.appforge.runtime.validation.KeyValidator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class RecordServiceImpl implements RecordService {

    private final RecordRepository repository;
    private final WorkflowClient workflowClient;
    private final RuntimeMapper mapper;
    private final CurrentUser currentUser;
    private final boolean rulesEnabled;
    private final CollectionService collectionService;

    public RecordServiceImpl(RecordRepository repository, WorkflowClient workflowClient, RuntimeMapper mapper,
                             CurrentUser currentUser,
                             @Value("${appforge.rules.enabled:true}") boolean rulesEnabled,
                             CollectionService collectionService) {
        this.repository = repository;
        this.collectionService = collectionService;
        this.workflowClient = workflowClient;
        this.mapper = mapper;
        this.currentUser = currentUser;
        this.rulesEnabled = rulesEnabled;
    }

    @Override
    public RecordResponse create(String tenantId, Long applicationId, String key, RecordRequest request,
                                 RuleTrigger trigger) {
        KeyValidator.require(key, "collection key");
        RuleTrigger t = trigger == null ? RuleTrigger.ON_CREATE : trigger;
        if (t == RuleTrigger.ON_UPDATE) {
            throw new BusinessRuleException("Trigger ON_UPDATE is not allowed when creating a record");
        }
        validateAgainstSchema(tenantId, applicationId, key, request.data(), null);
        Evaluated ev = evaluate(tenantId, applicationId, t, key, request.data());
        RecordEntity e = new RecordEntity();
        e.setTenantId(tenantId);
        e.setApplicationId(applicationId);
        e.setCollectionKey(key);
        e.setData(mapper.toJson(ev.data()));
        e.setCreatedBy(currentUser.id());
        e.setUpdatedBy(currentUser.id());
        return mapper.toResponse(repository.save(e), ev.actions());
    }

    @Override
    @Transactional(readOnly = true)
    public RecordResponse get(String tenantId, Long applicationId, String key, Long id) {
        return mapper.toResponse(find(tenantId, applicationId, key, id), null);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<RecordResponse> search(String tenantId, Long applicationId, String key, String field,
                                               String value, Pageable pageable) {
        String textPattern = null;
        String rawPattern = null;
        if (StringUtils.hasText(field) && value != null) {
            KeyValidator.require(field, "filter field");
            String escapedText = mapper.toJson(value); // quoted + JSON-escaped
            textPattern = "%" + likeEscape("\"" + field + "\":" + escapedText) + "%";
            rawPattern = "%" + likeEscape("\"" + field + "\":" + value) + "%";
        }
        return PageResponse.of(repository.search(tenantId, applicationId, key, textPattern, rawPattern, pageable),
                r -> mapper.toResponse(r, null));
    }

    @Override
    public RecordResponse update(String tenantId, Long applicationId, String key, Long id, RecordRequest request) {
        RecordEntity e = find(tenantId, applicationId, key, id);
        if (request.version() != null && request.version() != e.getRowVersion()) {
            throw new OptimisticLockingFailureException("Record " + id + " was changed by someone else");
        }
        validateAgainstSchema(tenantId, applicationId, key, request.data(), id);
        Evaluated ev = evaluate(tenantId, applicationId, RuleTrigger.ON_UPDATE, key, request.data());
        e.setData(mapper.toJson(ev.data()));
        e.setUpdatedBy(currentUser.id());
        return mapper.toResponse(repository.saveAndFlush(e), ev.actions());
    }

    @Override
    public void delete(String tenantId, Long applicationId, String key, Long id) {
        repository.delete(find(tenantId, applicationId, key, id));
    }

    private Evaluated evaluate(String tenantId, Long applicationId, RuleTrigger trigger, String key,
                               Map<String, Object> data) {
        if (!rulesEnabled) {
            return new Evaluated(data, List.of());
        }
        RuleEvaluationResult result = workflowClient.evaluate(tenantId, applicationId, trigger, key, data);
        if (result == null) {
            return new Evaluated(data, List.of());
        }
        if (!result.valid()) {
            throw new RuleValidationException(toErrorMap(result.errors()));
        }
        Map<String, Object> saved = result.updatedData() != null ? result.updatedData() : data;
        return new Evaluated(saved, result.actionsToRun() == null ? List.of() : result.actionsToRun());
    }

    /** Errors as {field: message}; plain strings (or errors without a field) become rule[i]. */
    private static Map<String, String> toErrorMap(List<Object> errors) {
        Map<String, String> map = new LinkedHashMap<>();
        if (errors == null) {
            return map;
        }
        for (int i = 0; i < errors.size(); i++) {
            Object err = errors.get(i);
            if (err instanceof Map<?, ?> m && m.get("message") != null) {
                Object field = m.get("field");
                map.putIfAbsent(field != null ? field.toString() : "rule[" + i + "]", m.get("message").toString());
            } else {
                map.put("rule[" + i + "]", String.valueOf(err));
            }
        }
        return map;
    }

    /**
     * When the collection has a CMS schema: field types/required (422 with fieldErrors) and unique fields
     * (no other record of the collection with the same value).
     */
    private void validateAgainstSchema(String tenantId, Long applicationId, String key, Map<String, Object> data,
                                       Long selfId) {
        Optional<CollectionResponse> schema = collectionService.find(tenantId, applicationId, key);
        if (schema.isEmpty()) {
            return;
        }
        Map<String, String> errors = RecordDataValidator.validate(schema.get().fields(), data);
        for (CollectionResponse.FieldDef f : schema.get().fields()) {
            Object value = data.get(f.key());
            if (f.unique() && value != null && !errors.containsKey(f.key())
                    && !(value instanceof String s && s.isBlank()) && isTaken(tenantId, applicationId, key, f.key(),
                    value, selfId)) {
                errors.put(f.key(), "must be unique");
            }
        }
        if (!errors.isEmpty()) {
            throw new RecordValidationException("Record does not match the collection fields", errors);
        }
    }

    private boolean isTaken(String tenantId, Long applicationId, String key, String field, Object value,
                            Long selfId) {
        String raw = value instanceof String ? (String) value : String.valueOf(value);
        String textPattern = "%" + likeEscape("\"" + field + "\":" + mapper.toJson(raw)) + "%";
        String rawPattern = "%" + likeEscape("\"" + field + "\":" + raw) + "%";
        return repository.search(tenantId, applicationId, key, textPattern, rawPattern, PageRequest.of(0, 100))
                .stream()
                .filter(r -> !r.getId().equals(selfId))
                .anyMatch(r -> String.valueOf(mapper.toMap(r.getData()).get(field)).equals(raw));
    }

    private static String likeEscape(String s) {
        return s.replace("!", "!!").replace("%", "!%").replace("_", "!_").replace("[", "![");
    }

    private RecordEntity find(String tenantId, Long applicationId, String key, Long id) {
        return repository.findByIdAndTenantIdAndApplicationIdAndCollectionKey(id, tenantId, applicationId, key)
                .orElseThrow(() -> new ResourceNotFoundException("Record", id));
    }

    private record Evaluated(Map<String, Object> data, List<Object> actions) {
    }
}
