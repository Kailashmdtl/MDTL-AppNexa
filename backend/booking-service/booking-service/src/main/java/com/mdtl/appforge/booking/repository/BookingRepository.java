package com.mdtl.appforge.booking.repository;

import com.mdtl.appforge.booking.constants.BookingStatus;
import com.mdtl.appforge.booking.entity.BookingEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<BookingEntity, Long>, JpaSpecificationExecutor<BookingEntity> {

    Optional<BookingEntity> findByIdAndApplicationId(Long id, Long applicationId);

    Optional<BookingEntity> findByApplicationIdAndReference(Long applicationId, String reference);

    boolean existsByReference(String reference);

    Page<BookingEntity> findAllByApplicationIdAndMemberId(Long applicationId, Long memberId, Pageable pageable);

    /** Bookings of these staff members with one of the statuses that overlap [from, to). */
    @Query("select b from BookingEntity b where b.staffId in :staffIds and b.status in :statuses "
            + "and b.startAt < :to and b.endAt > :from")
    List<BookingEntity> findOverlapping(@Param("staffIds") Collection<Long> staffIds,
                                        @Param("statuses") Collection<BookingStatus> statuses,
                                        @Param("from") Instant from, @Param("to") Instant to);

    /** Confirmed bookings not yet reminded that start in (now, horizon]. */
    @Query("select b from BookingEntity b where b.status = :status and b.reminderSentAt is null "
            + "and b.startAt > :now and b.startAt <= :horizon order by b.startAt asc")
    List<BookingEntity> findReminderCandidates(@Param("status") BookingStatus status, @Param("now") Instant now,
                                               @Param("horizon") Instant horizon);

    /** Claims a reminder; returns 1 only for the first caller, so each booking is reminded once. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update BookingEntity b set b.reminderSentAt = :now where b.id = :id and b.reminderSentAt is null")
    int markReminderSent(@Param("id") Long id, @Param("now") Instant now);

    static Specification<BookingEntity> filter(Long applicationId, String tenantId, Instant from, Instant to,
                                               Long staffId, Long serviceId, BookingStatus status) {
        return (root, query, cb) -> {
            var p = cb.conjunction();
            p = cb.and(p, cb.equal(root.get("applicationId"), applicationId));
            p = cb.and(p, cb.equal(root.get("tenantId"), tenantId));
            if (from != null) {
                p = cb.and(p, cb.greaterThanOrEqualTo(root.get("startAt"), from));
            }
            if (to != null) {
                p = cb.and(p, cb.lessThan(root.get("startAt"), to));
            }
            if (staffId != null) {
                p = cb.and(p, cb.equal(root.get("staffId"), staffId));
            }
            if (serviceId != null) {
                p = cb.and(p, cb.equal(root.get("serviceId"), serviceId));
            }
            if (status != null) {
                p = cb.and(p, cb.equal(root.get("status"), status));
            }
            return p;
        };
    }
}
