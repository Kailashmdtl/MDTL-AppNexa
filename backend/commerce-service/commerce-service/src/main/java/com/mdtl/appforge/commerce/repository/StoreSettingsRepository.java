package com.mdtl.appforge.commerce.repository;

import com.mdtl.appforge.commerce.entity.StoreSettingsEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StoreSettingsRepository extends JpaRepository<StoreSettingsEntity, Long> {

    Optional<StoreSettingsEntity> findByAppId(Long appId);
}
