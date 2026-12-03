package com.mdtl.appforge.booking.repository;

import com.mdtl.appforge.booking.entity.StaffEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface StaffRepository extends JpaRepository<StaffEntity, Long> {

    List<StaffEntity> findAllByApplicationIdOrderByNameAsc(Long applicationId);

    Optional<StaffEntity> findByIdAndApplicationId(Long id, Long applicationId);

    List<StaffEntity> findAllByApplicationIdAndIdIn(Long applicationId, Collection<Long> ids);

    /**
     * Locks the staff row (SQL Server: UPDLOCK/HOLDLOCK, H2: FOR UPDATE) until the transaction ends. Every booking
     * write for a staff member takes this lock first, so slot re-check + insert are serialised per staff member.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from StaffEntity s where s.id = :id")
    Optional<StaffEntity> lockById(@Param("id") Long id);
}
