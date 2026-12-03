package com.mdtl.appforge.booking.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/** Per-application booking settings; an application without a row uses the defaults below. */
@Entity
@Table(name = "booking_settings")
@Getter
@Setter
public class BookingSettingsEntity {

    public static final String DEFAULT_TIMEZONE = "UTC";
    public static final int DEFAULT_MIN_NOTICE_MINUTES = 0;
    public static final int DEFAULT_MAX_ADVANCE_DAYS = 60;
    public static final boolean DEFAULT_AUTO_CONFIRM = true;
    public static final int DEFAULT_CANCELLATION_HOURS = 24;
    public static final int DEFAULT_REMINDER_HOURS_BEFORE = 24;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, length = 64)
    private String tenantId;

    @Column(name = "application_id", nullable = false, unique = true)
    private Long applicationId;

    @Column(nullable = false, length = 64)
    private String timezone = DEFAULT_TIMEZONE;

    @Column(name = "min_notice_minutes", nullable = false)
    private int minNoticeMinutes = DEFAULT_MIN_NOTICE_MINUTES;

    @Column(name = "max_advance_days", nullable = false)
    private int maxAdvanceDays = DEFAULT_MAX_ADVANCE_DAYS;

    @Column(name = "auto_confirm", nullable = false)
    private boolean autoConfirm = DEFAULT_AUTO_CONFIRM;

    @Column(name = "cancellation_hours", nullable = false)
    private int cancellationHours = DEFAULT_CANCELLATION_HOURS;

    @Column(name = "reminder_hours_before", nullable = false)
    private int reminderHoursBefore = DEFAULT_REMINDER_HOURS_BEFORE;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @Version
    @Column(name = "row_version", nullable = false)
    private Long rowVersion;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public static BookingSettingsEntity defaults(String tenantId, Long applicationId) {
        BookingSettingsEntity s = new BookingSettingsEntity();
        s.setTenantId(tenantId);
        s.setApplicationId(applicationId);
        return s;
    }
}
