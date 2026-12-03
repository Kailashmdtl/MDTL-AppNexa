-- CMS collection schemas (one per app and key). The column is collection_key because KEY is reserved in SQL Server.
CREATE TABLE runtime_collections (
    id              BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    tenant_id       NVARCHAR(64)   DEFAULT 'default' NOT NULL,
    app_id          BIGINT         NOT NULL,
    collection_key  NVARCHAR(100)  NOT NULL,
    name            NVARCHAR(150)  NOT NULL,
    fields          NVARCHAR(MAX)  NOT NULL,
    permissions     NVARCHAR(MAX)  NOT NULL,
    slug_field      NVARCHAR(100)  NULL,
    created_by      NVARCHAR(64)   NULL,
    created_at      DATETIME2      NOT NULL,
    updated_by      NVARCHAR(64)   NULL,
    updated_at      DATETIME2      NULL,
    row_version     BIGINT         DEFAULT 0 NOT NULL,
    CONSTRAINT uk_runtime_collections_app_key UNIQUE (tenant_id, app_id, collection_key)
);

-- Visitors of a published site (not AppForge platform users).
CREATE TABLE runtime_site_members (
    id              BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    tenant_id       NVARCHAR(64)   DEFAULT 'default' NOT NULL,
    app_id          BIGINT         NOT NULL,
    email           NVARCHAR(254)  NOT NULL,
    password_hash   NVARCHAR(100)  NOT NULL,
    display_name    NVARCHAR(150)  NULL,
    status          NVARCHAR(20)   DEFAULT 'ACTIVE' NOT NULL,
    roles           NVARCHAR(MAX)  NULL,
    created_at      DATETIME2      NOT NULL,
    last_login_at   DATETIME2      NULL,
    row_version     BIGINT         DEFAULT 0 NOT NULL,
    CONSTRAINT uk_runtime_site_members_app_email UNIQUE (tenant_id, app_id, email)
);
CREATE INDEX ix_runtime_site_members_app ON runtime_site_members (tenant_id, app_id);
