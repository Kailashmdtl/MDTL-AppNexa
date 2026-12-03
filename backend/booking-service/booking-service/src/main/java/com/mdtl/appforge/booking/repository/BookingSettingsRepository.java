package com.mdtl.appforge.booking.repository;

import com.mdtl.appforge.booking.entity.BookingSettingsEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BookingSettingsRepository extends JpaRepository<BookingSettingsEntity, Long> {

    Optional<BookingSettingsEntity> findByApplicationId(Long applicationId);

    List<BookingSettingsEntity> findAllByApplicationIdIn(Collection<Long> applicationIds);
}
