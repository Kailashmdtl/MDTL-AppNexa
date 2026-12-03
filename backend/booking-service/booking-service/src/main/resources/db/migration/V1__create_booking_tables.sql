CREATE TABLE booking_settings (
    id                     BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    tenant_id              NVARCHAR(64)  DEFAULT 'default' NOT NULL,
    application_id         BIGINT        NOT NULL,
    timezone               NVARCHAR(64)  DEFAULT 'UTC' NOT NULL,
    min_notice_minutes     INT           DEFAULT 0 NOT NULL,
    max_advance_days       INT           DEFAULT 60 NOT NULL,
    auto_confirm           BIT           DEFAULT 1 NOT NULL,
    cancellation_hours     INT           DEFAULT 24 NOT NULL,
    reminder_hours_before  INT           DEFAULT 24 NOT NULL,
    created_at             DATETIME2     NOT NULL,
    updated_at             DATETIME2     NULL,
    row_version            BIGINT        DEFAULT 0 NOT NULL,
    CONSTRAINT uk_booking_settings_app UNIQUE (application_id)
);

CREATE TABLE booking_staff (
    id              BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    tenant_id       NVARCHAR(64)   DEFAULT 'default' NOT NULL,
    application_id  BIGINT         NOT NULL,
    name            NVARCHAR(150)  NOT NULL,
    email           NVARCHAR(254)  NULL,
    timezone        NVARCHAR(64)   DEFAULT 'UTC' NOT NULL,
    created_at      DATETIME2      NOT NULL,
    updated_at      DATETIME2      NULL,
    row_version     BIGINT         DEFAULT 0 NOT NULL
);
CREATE INDEX ix_booking_staff_app ON booking_staff (application_id);

CREATE TABLE booking_staff_hours (
    staff_id     BIGINT      NOT NULL,
    day_of_week  VARCHAR(3)  NOT NULL,
    from_time    VARCHAR(5)  NOT NULL,
    to_time      VARCHAR(5)  NOT NULL,
    CONSTRAINT fk_booking_staff_hours_staff FOREIGN KEY (staff_id) REFERENCES booking_staff (id) ON DELETE CASCADE
);
CREATE INDEX ix_booking_staff_hours_staff ON booking_staff_hours (staff_id);

CREATE TABLE booking_time_off (
    id              BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    staff_id        BIGINT         NOT NULL,
    application_id  BIGINT         NOT NULL,
    from_at         DATETIME2      NOT NULL,
    to_at           DATETIME2      NOT NULL,
    reason          NVARCHAR(500)  NULL,
    created_at      DATETIME2      NOT NULL,
    CONSTRAINT fk_booking_time_off_staff FOREIGN KEY (staff_id) REFERENCES booking_staff (id) ON DELETE CASCADE
);
CREATE INDEX ix_booking_time_off_staff ON booking_time_off (staff_id, from_at);

CREATE TABLE booking_services (
    id                BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    tenant_id         NVARCHAR(64)    DEFAULT 'default' NOT NULL,
    application_id    BIGINT          NOT NULL,
    name              NVARCHAR(150)   NOT NULL,
    slug              NVARCHAR(150)   NOT NULL,
    description       NVARCHAR(4000)  NULL,
    duration_minutes  INT             NOT NULL,
    buffer_minutes    INT             DEFAULT 0 NOT NULL,
    price             DECIMAL(19,2)   DEFAULT 0 NOT NULL,
    currency          VARCHAR(3)      DEFAULT 'INR' NOT NULL,
    capacity          INT             DEFAULT 1 NOT NULL,
    active            BIT             DEFAULT 1 NOT NULL,
    location_type     VARCHAR(20)     DEFAULT 'ONSITE' NOT NULL,
    location          NVARCHAR(500)   NULL,
    created_at        DATETIME2       NOT NULL,
    updated_at        DATETIME2       NULL,
    row_version       BIGINT          DEFAULT 0 NOT NULL,
    CONSTRAINT uk_booking_services_slug UNIQUE (application_id, slug)
);

CREATE TABLE booking_service_staff (
    service_id  BIGINT NOT NULL,
    staff_id    BIGINT NOT NULL,
    CONSTRAINT pk_booking_service_staff PRIMARY KEY (service_id, staff_id),
    CONSTRAINT fk_booking_service_staff_service FOREIGN KEY (service_id) REFERENCES booking_services (id) ON DELETE CASCADE,
    CONSTRAINT fk_booking_service_staff_staff FOREIGN KEY (staff_id) REFERENCES booking_staff (id) ON DELETE CASCADE
);

CREATE TABLE booking_bookings (
    id                BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    tenant_id         NVARCHAR(64)   DEFAULT 'default' NOT NULL,
    application_id    BIGINT         NOT NULL,
    service_id        BIGINT         NOT NULL,
    staff_id          BIGINT         NOT NULL,
    reference         VARCHAR(32)    NOT NULL,
    status            VARCHAR(20)    NOT NULL,
    start_at          DATETIME2      NOT NULL,
    end_at            DATETIME2      NOT NULL,
    customer_name     NVARCHAR(150)  NOT NULL,
    customer_email    NVARCHAR(254)  NOT NULL,
    customer_phone    NVARCHAR(40)   NULL,
    notes             NVARCHAR(2000) NULL,
    member_id         BIGINT         NULL,
    reminder_sent_at  DATETIME2      NULL,
    cancelled_at      DATETIME2      NULL,
    created_at        DATETIME2      NOT NULL,
    updated_at        DATETIME2      NULL,
    row_version       BIGINT         DEFAULT 0 NOT NULL,
    CONSTRAINT uk_booking_bookings_reference UNIQUE (reference),
    CONSTRAINT fk_booking_bookings_service FOREIGN KEY (service_id) REFERENCES booking_services (id),
    CONSTRAINT fk_booking_bookings_staff FOREIGN KEY (staff_id) REFERENCES booking_staff (id)
);
CREATE INDEX ix_booking_bookings_staff_start ON booking_bookings (staff_id, start_at);
CREATE INDEX ix_booking_bookings_app_start ON booking_bookings (application_id, start_at);
CREATE INDEX ix_booking_bookings_member ON booking_bookings (application_id, member_id);
CREATE INDEX ix_booking_bookings_reminder ON booking_bookings (status, reminder_sent_at, start_at);
