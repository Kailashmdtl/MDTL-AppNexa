package com.mdtl.appforge.runtime.repository;

import com.mdtl.appforge.runtime.entity.RecordEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface RecordRepository extends JpaRepository<RecordEntity, Long> {

    Optional<RecordEntity> findByIdAndTenantIdAndApplicationIdAndCollectionKey(Long id, String tenantId,
                                                                             Long applicationId,
                                                                             String collectionKey);

    /**
     * Portable JSON filter (works on SQL Server and H2): the stored data is compact JSON, so
     * {@code "field":"value"} (string) or {@code "field":value} (number/boolean) is matched with LIKE.
     */
    @Query("""
            select r from RecordEntity r
            where r.tenantId = :tenantId and r.applicationId = :applicationId and r.collectionKey = :key
              and (:textPattern is null or r.data like :textPattern escape '!' or r.data like :rawPattern escape '!')
            """)
    Page<RecordEntity> search(@Param("tenantId") String tenantId,
                              @Param("applicationId") Long applicationId,
                              @Param("key") String key,
                              @Param("textPattern") String textPattern,
                              @Param("rawPattern") String rawPattern,
                              Pageable pageable);
}
