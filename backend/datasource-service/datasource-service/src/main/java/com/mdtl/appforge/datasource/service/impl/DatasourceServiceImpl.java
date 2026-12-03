package com.mdtl.appforge.datasource.service.impl;

import com.mdtl.appforge.datasource.constants.ApiPaths;
import com.mdtl.appforge.datasource.constants.DatasourceType;
import com.mdtl.appforge.datasource.dto.request.DatasourceRequest;
import com.mdtl.appforge.datasource.dto.response.ConnectionTestResponse;
import com.mdtl.appforge.datasource.dto.response.DatasourceResponse;
import com.mdtl.appforge.datasource.dto.response.PageResponse;
import com.mdtl.appforge.datasource.dto.response.SchemaResponse;
import com.mdtl.appforge.datasource.entity.DatasourceEntity;
import com.mdtl.appforge.datasource.exception.BusinessRuleException;
import com.mdtl.appforge.datasource.exception.DuplicateResourceException;
import com.mdtl.appforge.datasource.exception.ResourceNotFoundException;
import com.mdtl.appforge.datasource.mapper.DatasourceMapper;
import com.mdtl.appforge.datasource.mapper.JsonColumns;
import com.mdtl.appforge.datasource.repository.DatasourceRepository;
import com.mdtl.appforge.datasource.repository.QueryRepository;
import com.mdtl.appforge.datasource.security.CurrentUser;
import com.mdtl.appforge.datasource.security.SecretCipher;
import com.mdtl.appforge.datasource.service.DatasourceService;
import com.mdtl.appforge.datasource.service.execution.JdbcExecutor;
import com.mdtl.appforge.datasource.service.execution.RestExecutor;
import com.mdtl.appforge.datasource.validation.ConnectionSettingsValidator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional
public class DatasourceServiceImpl implements DatasourceService {

    private final DatasourceRepository repository;
    private final QueryRepository queryRepository;
    private final DatasourceMapper mapper;
    private final SecretCipher cipher;
    private final CurrentUser currentUser;
    private final JdbcExecutor jdbc;
    private final RestExecutor rest;
    private final boolean allowH2;

    public DatasourceServiceImpl(DatasourceRepository repository, QueryRepository queryRepository,
                                 DatasourceMapper mapper, SecretCipher cipher, CurrentUser currentUser,
                                 JdbcExecutor jdbc, RestExecutor rest,
                                 @Value("${appforge.datasource.allow-h2:false}") boolean allowH2) {
        this.repository = repository;
        this.queryRepository = queryRepository;
        this.mapper = mapper;
        this.cipher = cipher;
        this.currentUser = currentUser;
        this.jdbc = jdbc;
        this.rest = rest;
        this.allowH2 = allowH2;
    }

    @Override
    public DatasourceResponse create(String tenantId, DatasourceRequest request) {
        ConnectionSettingsValidator.validate(request, allowH2);
        if (repository.existsByTenantIdAndName(tenantId, request.name().trim())) {
            throw new DuplicateResourceException("A datasource named '" + request.name().trim() + "' already exists");
        }
        DatasourceEntity e = new DatasourceEntity();
        mapper.apply(e, request);
        e.setTenantId(tenantId);
        e.setCreatedBy(currentUser.id());
        applySecret(e, request.secret());
        return mapper.toResponse(repository.save(e));
    }

    @Override
    @Transactional(readOnly = true)
    public DatasourceResponse get(String tenantId, Long id) {
        return mapper.toResponse(find(tenantId, id));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<DatasourceResponse> search(String tenantId, DatasourceType type, String search,
                                                   Pageable pageable) {
        String term = StringUtils.hasText(search) ? search.trim() : null;
        return PageResponse.of(repository.search(tenantId, type, term, pageable), mapper::toResponse);
    }

    @Override
    public DatasourceResponse update(String tenantId, Long id, DatasourceRequest request) {
        ConnectionSettingsValidator.validate(request, allowH2);
        DatasourceEntity e = find(tenantId, id);
        String name = request.name().trim();
        if (!name.equals(e.getName()) && repository.existsByTenantIdAndNameAndIdNot(tenantId, name, id)) {
            throw new DuplicateResourceException("A datasource named '" + name + "' already exists");
        }
        if (e.getType().isJdbc() != request.type().isJdbc() && queryRepository.existsByDatasourceId(id)) {
            throw new BusinessRuleException("Cannot switch between SQL and REST while queries use this datasource");
        }
        mapper.apply(e, request);
        applySecret(e, request.secret());
        e.setUpdatedBy(currentUser.id());
        return mapper.toResponse(repository.save(e));
    }

    @Override
    public void delete(String tenantId, Long id) {
        DatasourceEntity e = find(tenantId, id);
        if (queryRepository.existsByDatasourceId(id)) {
            throw new BusinessRuleException("Datasource is used by queries; delete them first");
        }
        repository.delete(e);
    }

    @Override
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public ConnectionTestResponse testConnection(String tenantId, Long id) {
        DatasourceEntity e = find(tenantId, id);
        String secret = secretOf(e);
        long start = System.nanoTime();
        try {
            String message = e.getType().isJdbc()
                    ? "Connected to " + jdbc.test(e, secret)
                    : "Reachable: " + rest.test(e, JsonColumns.headers(e.getHeadersJson()), secret);
            return new ConnectionTestResponse(true, message, (System.nanoTime() - start) / 1_000_000);
        } catch (BusinessRuleException ex) {
            throw ex;
        } catch (Exception ex) {
            return new ConnectionTestResponse(false, "Connection failed: " + ex.getMessage(),
                    (System.nanoTime() - start) / 1_000_000);
        }
    }

    @Override
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public SchemaResponse schema(String tenantId, Long id) {
        DatasourceEntity e = find(tenantId, id);
        if (!e.getType().isJdbc()) {
            throw new BusinessRuleException("Schema browsing is only available for SQL datasources");
        }
        return jdbc.schema(e, secretOf(e));
    }

    /** null or "******" keeps the stored secret, "" clears it, anything else is encrypted and stored. */
    private void applySecret(DatasourceEntity e, String secret) {
        if (secret == null || ApiPaths.MASKED_SECRET.equals(secret)) {
            return;
        }
        e.setSecretEncrypted(secret.isEmpty() ? null : cipher.encrypt(secret));
    }

    private String secretOf(DatasourceEntity e) {
        return e.getSecretEncrypted() == null ? null : cipher.decrypt(e.getSecretEncrypted());
    }

    private DatasourceEntity find(String tenantId, Long id) {
        return repository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Datasource", id));
    }
}
