CREATE TABLE designer_pages (
    id               BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    tenant_id        NVARCHAR(64)   DEFAULT 'default' NOT NULL,
    application_id   BIGINT         NOT NULL,
    name             NVARCHAR(150)  NOT NULL,
    slug             NVARCHAR(150)  NOT NULL,
    route_path       NVARCHAR(300)  NOT NULL,
    sort_order       INT            DEFAULT 0 NOT NULL,
    is_home          BIT            DEFAULT 0 NOT NULL,
    layout_json      NVARCHAR(MAX)  NOT NULL,
    styles           NVARCHAR(MAX)  NULL,
    settings_json    NVARCHAR(MAX)  NULL,
    current_version  INT            DEFAULT 1 NOT NULL,
    created_by       NVARCHAR(64)   NULL,
    created_at       DATETIME2      NOT NULL,
    updated_by       NVARCHAR(64)   NULL,
    updated_at       DATETIME2      NULL,
    row_version      BIGINT         DEFAULT 0 NOT NULL,
    CONSTRAINT uk_designer_pages_app_slug UNIQUE (tenant_id, application_id, slug)
);
CREATE INDEX ix_designer_pages_app ON designer_pages (tenant_id, application_id);

CREATE TABLE designer_page_versions (
    id               BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    page_id          BIGINT         NOT NULL,
    version_number   INT            NOT NULL,
    layout_json      NVARCHAR(MAX)  NOT NULL,
    styles           NVARCHAR(MAX)  NULL,
    settings_json    NVARCHAR(MAX)  NULL,
    comment          NVARCHAR(500)  NULL,
    created_by       NVARCHAR(64)   NULL,
    created_at       DATETIME2      NOT NULL,
    CONSTRAINT fk_designer_page_versions_page FOREIGN KEY (page_id) REFERENCES designer_pages (id) ON DELETE CASCADE,
    CONSTRAINT uk_designer_page_versions UNIQUE (page_id, version_number)
);

CREATE TABLE designer_forms (
    id               BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    tenant_id        NVARCHAR(64)   DEFAULT 'default' NOT NULL,
    application_id   BIGINT         NOT NULL,
    name             NVARCHAR(150)  NOT NULL,
    display          NVARCHAR(20)   DEFAULT 'FORM' NOT NULL,
    schema_json      NVARCHAR(MAX)  NOT NULL,
    created_by       NVARCHAR(64)   NULL,
    created_at       DATETIME2      NOT NULL,
    updated_by       NVARCHAR(64)   NULL,
    updated_at       DATETIME2      NULL,
    row_version      BIGINT         DEFAULT 0 NOT NULL
);
CREATE INDEX ix_designer_forms_app ON designer_forms (tenant_id, application_id);
