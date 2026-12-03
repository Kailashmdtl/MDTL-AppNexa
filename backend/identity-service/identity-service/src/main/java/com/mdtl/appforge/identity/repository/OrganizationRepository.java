package com.mdtl.appforge.identity.repository;

import com.mdtl.appforge.identity.entity.OrganizationEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrganizationRepository extends JpaRepository<OrganizationEntity, String> {
}
