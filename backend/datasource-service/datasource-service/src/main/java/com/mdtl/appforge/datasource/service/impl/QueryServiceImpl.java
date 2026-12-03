package com.mdtl.appforge.datasource.service.impl;

import com.mdtl.appforge.datasource.dto.request.ExecuteQueryRequest;
import com.mdtl.appforge.datasource.dto.request.QueryRequest;
import com.mdtl.appforge.datasource.dto.response.PageResponse;
import com.mdtl.appforge.datasource.dto.response.QueryResponse;
import com.mdtl.appforge.datasource.dto.response.QueryResultResponse;
import com.mdtl.appforge.datasource.entity.DatasourceEntity;
import com.mdtl.appforge.datasource.entity.QueryEntity;
import com.mdtl.appforge.datasource.exception.BusinessRuleException;
import com.mdtl.appforge.datasource.exception.DuplicateResourceException;
import com.mdtl.appforge.datasource.exception.ResourceNotFoundException;
import com.mdtl.appforge.datasource.mapper.JsonColumns;
import com.mdtl.appforge.datasource.mapper.QueryMapper;
import com.mdtl.appforge.datasource.repository.DatasourceRepository;
import com.mdtl.appforge.datasource.repository.QueryRepository;
import com.mdtl.appforge.datasource.security.CurrentUser;
import com.mdtl.appforge.datasource.security.SecretCipher;
import com.mdtl.appforge.datasource.service.QueryService;
import com.mdtl.appforge.datasource.service.execution.JdbcExecutor;
import com.mdtl.appforge.datasource.service.execution.RestExecutor;
import com.mdtl.appforge.datasource.service.execution.SqlTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional
public class QueryServiceImpl implements QueryService {

    private final QueryRepository repository;
    private final DatasourceRepository datasourceRepository;
    private final QueryMapper mapper;
    private final SecretCipher cipher;
    private final CurrentUser currentUser;
    private final JdbcExecutor jdbc;
    private final RestExecutor rest;
    private final int defaultRowLimit;
    private final int maxRowLimit;

    public QueryServiceImpl(QueryRepository repository, DatasourceRepository datasourceRepository, QueryMapper mapper,
                            SecretCipher cipher, CurrentUser currentUser, JdbcExecutor jdbc, RestExecutor rest,
                            @Value("${appforge.datasource.default-row-limit:1000}") int defaultRowLimit,
                            @Value("${appforge.datasource.max-row-limit:10000}") int maxRowLimit) {
        this.repository = repository;
        this.datasourceRepository = datasourceRepository;
        this.mapper = mapper;
        this.cipher = cipher;
        this.currentUser = currentUser;
        this.jdbc = jdbc;
        this.rest = rest;
        this.defaultRowLimit = defaultRowLimit;
        this.maxRowLimit = maxRowLimit;
    }

    @Override
    public QueryResponse create(String tenantId, QueryRequest request) {
        checkAgainstDatasource(tenantId, request);
        if (repository.existsByTenantIdAndApplicationIdAndName(tenantId, request.applicationId(), request.name().trim())) {
            throw new DuplicateResourceException("A query named '" + request.name().trim()
                    + "' already exists in this application");
        }
        QueryEntity e = new QueryEntity();
        mapper.apply(e, request);
        e.setTenantId(tenantId);
        e.setCreatedBy(currentUser.id());
        return mapper.toResponse(repository.save(e));
    }

    @Override
    @Transactional(readOnly = true)
    public QueryResponse get(String tenantId, Long id) {
        return mapper.toResponse(find(tenantId, id));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<QueryResponse> search(String tenantId, Long applicationId, Long datasourceId,
                                              Pageable pageable) {
        return PageResponse.of(repository.search(tenantId, applicationId, datasourceId, pageable), mapper::toResponse);
    }

    @Override
    public QueryResponse update(String tenantId, Long id, QueryRequest request) {
        QueryEntity e = find(tenantId, id);
        checkAgainstDatasource(tenantId, request);
        String name = request.name().trim();
        if (repository.existsByTenantIdAndApplicationIdAndNameAndIdNot(tenantId, request.applicationId(), name, id)) {
            throw new DuplicateResourceException("A query named '" + name + "' already exists in this application");
        }
        mapper.apply(e, request);
        e.setUpdatedBy(currentUser.id());
        return mapper.toResponse(repository.save(e));
    }

    @Override
    public void delete(String tenantId, Long id) {
        repository.delete(find(tenantId, id));
    }

    @Override
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public QueryResultResponse execute(String tenantId, Long id, ExecuteQueryRequest request) {
        QueryEntity q = find(tenantId, id);
        DatasourceEntity ds = datasource(tenantId, q.getDatasourceId());
        int limit = request == null || request.limit() == null ? defaultRowLimit
                : Math.min(Math.max(request.limit(), 1), maxRowLimit);
        var params = request == null ? null : request.params();
        var definitions = JsonColumns.parameters(q.getParametersJson());
        String secret = ds.getSecretEncrypted() == null ? null : cipher.decrypt(ds.getSecretEncrypted());
        if (ds.getType().isJdbc()) {
            return jdbc.execute(ds, secret, q.getSqlText(), definitions, params, limit, q.getTimeoutSeconds());
        }
        return rest.execute(ds, JsonColumns.headers(ds.getHeadersJson()), secret, mapper.restConfig(q),
                definitions, params, limit, q.getTimeoutSeconds());
    }

    private void checkAgainstDatasource(String tenantId, QueryRequest request) {
        DatasourceEntity ds = datasource(tenantId, request.datasourceId());
        if (ds.getType().isJdbc()) {
            if (!StringUtils.hasText(request.sql())) {
                throw new BusinessRuleException("sql is required for a SQL datasource");
            }
            SqlTemplate.ParsedSql parsed = SqlTemplate.parse(request.sql());
            if (ds.isReadOnly() && !SqlTemplate.isReadOnlyStatement(parsed.sql())) {
                throw new BusinessRuleException("Datasource is read-only: only a single SELECT statement is allowed");
            }
        } else if (request.rest() == null) {
            throw new BusinessRuleException("rest is required for a REST_API datasource");
        }
    }

    private DatasourceEntity datasource(String tenantId, Long id) {
        return datasourceRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Datasource", id));
    }

    private QueryEntity find(String tenantId, Long id) {
        return repository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Query", id));
    }
}
