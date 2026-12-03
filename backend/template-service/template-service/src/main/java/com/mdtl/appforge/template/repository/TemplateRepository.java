package com.mdtl.appforge.template.repository;

import com.mdtl.appforge.template.constants.TemplateCategory;
import com.mdtl.appforge.template.entity.TemplateEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface TemplateRepository extends JpaRepository<TemplateEntity, Long> {

    /** A template the tenant owns, or a built-in one. */
    @Query("select t from TemplateEntity t where t.id = :id and (t.tenantId = :tenantId or t.builtIn = true)")
    Optional<TemplateEntity> findVisible(@Param("id") Long id, @Param("tenantId") String tenantId);

    boolean existsByTenantIdAndName(String tenantId, String name);

    boolean existsByTenantIdAndNameAndIdNot(String tenantId, String name, Long id);

    @Query("""
            select t from TemplateEntity t
            where (t.tenantId = :tenantId or t.builtIn = true)
              and (:category is null or t.category = :category)
              and (:builtIn is null or t.builtIn = :builtIn)
              and (:search is null
                   or lower(t.name) like lower(concat('%', :search, '%'))
                   or lower(t.description) like lower(concat('%', :search, '%'))
                   or lower(t.tags) like lower(concat('%', :search, '%')))
            """)
    Page<TemplateEntity> search(@Param("tenantId") String tenantId,
                                @Param("category") TemplateCategory category,
                                @Param("builtIn") Boolean builtIn,
                                @Param("search") String search,
                                Pageable pageable);
}
