CREATE TABLE designer_sites (
    id               BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    tenant_id        NVARCHAR(64)   DEFAULT 'default' NOT NULL,
    application_id   BIGINT         NOT NULL,
    site_name        NVARCHAR(150)  NOT NULL,
    theme            NVARCHAR(MAX)  NULL,
    header           NVARCHAR(MAX)  NULL,
    footer           NVARCHAR(MAX)  NULL,
    menus            NVARCHAR(MAX)  NULL,
    favicon_url      NVARCHAR(1000) NULL,
    logo_url         NVARCHAR(1000) NULL,
    seo_defaults     NVARCHAR(MAX)  NULL,
    custom_domain    NVARCHAR(255)  NULL,
    published_at     DATETIME2      NULL,
    created_by       NVARCHAR(64)   NULL,
    created_at       DATETIME2      NOT NULL,
    updated_by       NVARCHAR(64)   NULL,
    updated_at       DATETIME2      NULL,
    row_version      BIGINT         DEFAULT 0 NOT NULL,
    CONSTRAINT uk_designer_sites_app UNIQUE (tenant_id, application_id)
);

ALTER TABLE designer_pages ADD seo NVARCHAR(MAX) NULL;
ALTER TABLE designer_pages ADD page_type NVARCHAR(20) DEFAULT 'STATIC' NOT NULL;
ALTER TABLE designer_pages ADD collection_key NVARCHAR(100) NULL;
ALTER TABLE designer_pages ADD url_pattern NVARCHAR(300) NULL;
