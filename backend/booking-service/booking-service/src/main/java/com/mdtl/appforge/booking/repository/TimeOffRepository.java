package com.mdtl.appforge.booking.repository;

import com.mdtl.appforge.booking.entity.TimeOffEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TimeOffRepository extends JpaRepository<TimeOffEntity, Long> {

    List<TimeOffEntity> findAllByStaffIdOrderByFromAtAsc(Long staffId);

    Optional<TimeOffEntity> findByIdAndStaffId(Long id, Long staffId);

    /** Time off of these staff members overlapping [from, to). */
    @Query("select t from TimeOffEntity t where t.staffId in :staffIds and t.fromAt < :to and t.toAt > :from")
    List<TimeOffEntity> findOverlapping(@Param("staffIds") Collection<Long> staffIds, @Param("from") Instant from,
                                        @Param("to") Instant to);
}
