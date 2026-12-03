package com.mdtl.appforge.commerce.repository;

import com.mdtl.appforge.commerce.entity.CategoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<CategoryEntity, Long> {

    List<CategoryEntity> findByAppIdOrderByNameAsc(Long appId);

    List<CategoryEntity> findByTenantIdAndAppIdOrderByNameAsc(String tenantId, Long appId);

    Optional<CategoryEntity> findByIdAndTenantIdAndAppId(Long id, String tenantId, Long appId);

    Optional<CategoryEntity> findByAppIdAndSlug(Long appId, String slug);

    boolean existsByAppIdAndSlug(Long appId, String slug);

    boolean existsByAppIdAndSlugAndIdNot(Long appId, String slug, Long id);

    boolean existsByParentId(Long parentId);

    long countByTenantIdAndAppIdAndIdIn(String tenantId, Long appId, java.util.Collection<Long> ids);
}
