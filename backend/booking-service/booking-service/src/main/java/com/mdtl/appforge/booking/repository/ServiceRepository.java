package com.mdtl.appforge.booking.repository;

import com.mdtl.appforge.booking.entity.ServiceEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ServiceRepository extends JpaRepository<ServiceEntity, Long> {

    List<ServiceEntity> findAllByApplicationIdOrderByNameAsc(Long applicationId);

    List<ServiceEntity> findAllByApplicationIdAndActiveTrueOrderByNameAsc(Long applicationId);

    List<ServiceEntity> findAllByIdIn(Collection<Long> ids);

    Optional<ServiceEntity> findByIdAndApplicationId(Long id, Long applicationId);

    Optional<ServiceEntity> findByApplicationIdAndSlug(Long applicationId, String slug);

    boolean existsByApplicationIdAndSlug(Long applicationId, String slug);

    boolean existsByApplicationIdAndSlugAndIdNot(Long applicationId, String slug, Long id);
}
