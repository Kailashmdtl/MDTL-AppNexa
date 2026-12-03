package com.mdtl.appforge.commerce.repository;

import com.mdtl.appforge.commerce.entity.ProductEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ProductRepository extends JpaRepository<ProductEntity, Long>, JpaSpecificationExecutor<ProductEntity> {

    Optional<ProductEntity> findByIdAndAppId(Long id, Long appId);

    Optional<ProductEntity> findByIdAndTenantIdAndAppId(Long id, String tenantId, Long appId);

    Optional<ProductEntity> findByAppIdAndSlugAndStatus(Long appId, String slug, String status);

    boolean existsByAppIdAndSlug(Long appId, String slug);

    boolean existsByAppIdAndSlugAndIdNot(Long appId, String slug, Long id);

    /** Removes a deleted category from every product of the app. */
    @Modifying
    @Query(value = "DELETE FROM commerce_product_categories WHERE category_id = :categoryId", nativeQuery = true)
    int unlinkCategory(@Param("categoryId") Long categoryId);
}
