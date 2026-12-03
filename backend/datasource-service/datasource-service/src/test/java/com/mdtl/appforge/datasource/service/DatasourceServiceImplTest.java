package com.mdtl.appforge.datasource.service;

import com.mdtl.appforge.datasource.TestEncryptionKeyInitializer;
import com.mdtl.appforge.datasource.constants.DatasourceType;
import com.mdtl.appforge.datasource.dto.request.DatasourceRequest;
import com.mdtl.appforge.datasource.entity.DatasourceEntity;
import com.mdtl.appforge.datasource.exception.BusinessRuleException;
import com.mdtl.appforge.datasource.exception.DuplicateResourceException;
import com.mdtl.appforge.datasource.exception.EncryptionNotConfiguredException;
import com.mdtl.appforge.datasource.mapper.DatasourceMapper;
import com.mdtl.appforge.datasource.repository.DatasourceRepository;
import com.mdtl.appforge.datasource.repository.QueryRepository;
import com.mdtl.appforge.datasource.security.CurrentUser;
import com.mdtl.appforge.datasource.security.SecretCipher;
import com.mdtl.appforge.datasource.service.execution.JdbcExecutor;
import com.mdtl.appforge.datasource.service.execution.RestExecutor;
import com.mdtl.appforge.datasource.service.impl.DatasourceServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class DatasourceServiceImplTest {

    private DatasourceRepository repository;
    private QueryRepository queryRepository;
    private SecretCipher cipher;

    @BeforeEach
    void setUp() {
        repository = mock(DatasourceRepository.class);
        queryRepository = mock(QueryRepository.class);
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        cipher = new SecretCipher(TestEncryptionKeyInitializer.randomKey());
    }

    private DatasourceServiceImpl service(SecretCipher c) {
        CurrentUser user = mock(CurrentUser.class);
        when(user.id()).thenReturn("u1");
        return new DatasourceServiceImpl(repository, queryRepository, new DatasourceMapper(), c, user,
                new JdbcExecutor(1, false), mock(RestExecutor.class), false);
    }

    @Test
    void secretIsEncryptedMaskedKeptAndCleared() {
        DatasourceServiceImpl service = service(cipher);
        var created = service.create("t1", req("pw1"));
        assertThat(created.secret()).isEqualTo("******");

        DatasourceEntity e = new DatasourceEntity();
        e.setId(1L);
        e.setTenantId("t1");
        e.setName("HR");
        e.setType(DatasourceType.SQLSERVER);
        e.setSecretEncrypted(cipher.encrypt("pw1"));
        String before = e.getSecretEncrypted();
        when(repository.findByIdAndTenantId(1L, "t1")).thenReturn(Optional.of(e));

        service.update("t1", 1L, req("******"));
        assertThat(e.getSecretEncrypted()).isEqualTo(before);
        service.update("t1", 1L, req("pw2"));
        assertThat(cipher.decrypt(e.getSecretEncrypted())).isEqualTo("pw2");
        var cleared = service.update("t1", 1L, req(""));
        assertThat(e.getSecretEncrypted()).isNull();
        assertThat(cleared.secret()).isNull();
    }

    @Test
    void savingSecretWithoutKeyFails() {
        assertThatThrownBy(() -> service(new SecretCipher("")).create("t1", req("pw")))
                .isInstanceOf(EncryptionNotConfiguredException.class);
        assertThat(service(new SecretCipher("")).create("t1", req(null)).hasSecret()).isFalse();
    }

    @Test
    void duplicateNameH2AndBadHostAreRejected() {
        when(repository.existsByTenantIdAndName("t1", "HR")).thenReturn(true);
        assertThatThrownBy(() -> service(cipher).create("t1", req(null))).isInstanceOf(DuplicateResourceException.class);
        assertThatThrownBy(() -> service(cipher).create("t1", new DatasourceRequest("x", DatasourceType.H2,
                null, null, "mem:x", null, null, null, null, null, null, false)))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> service(cipher).create("t1", new DatasourceRequest("y", DatasourceType.MYSQL,
                "db;password=x", null, null, null, null, null, null, null, null, false)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void datasourceInUseCannotBeDeleted() {
        DatasourceEntity e = new DatasourceEntity();
        when(repository.findByIdAndTenantId(2L, "t1")).thenReturn(Optional.of(e));
        when(queryRepository.existsByDatasourceId(2L)).thenReturn(true);
        assertThatThrownBy(() -> service(cipher).delete("t1", 2L)).isInstanceOf(BusinessRuleException.class);
        verify(repository, never()).delete(any());
    }

    private static DatasourceRequest req(String secret) {
        return new DatasourceRequest("HR", DatasourceType.SQLSERVER, "db.local", 1433, "hr", "app", null, null,
                null, null, secret, false);
    }
}
