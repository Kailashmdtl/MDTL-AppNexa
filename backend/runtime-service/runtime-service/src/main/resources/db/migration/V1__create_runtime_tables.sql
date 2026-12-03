CREATE TABLE runtime_deployments (
    id              BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    tenant_id       NVARCHAR(64)   DEFAULT 'default' NOT NULL,
    application_id  BIGINT         NOT NULL,
    app_slug        NVARCHAR(150)  NOT NULL,
    version         INT            NOT NULL,
    app_version     INT            NULL,
    snapshot        NVARCHAR(MAX)  NOT NULL,
    active          BIT            DEFAULT 0 NOT NULL,
    deployed_by     NVARCHAR(64)   NULL,
    deployed_at     DATETIME2      NOT NULL,
    row_version     BIGINT         DEFAULT 0 NOT NULL,
    CONSTRAINT uk_runtime_deployments_app_version UNIQUE (tenant_id, application_id, version)
);
CREATE INDEX ix_runtime_deployments_slug ON runtime_deployments (tenant_id, app_slug, active);

CREATE TABLE runtime_records (
    id              BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    tenant_id       NVARCHAR(64)   DEFAULT 'default' NOT NULL,
    application_id  BIGINT         NOT NULL,
    collection_key  NVARCHAR(100)  NOT NULL,
    data            NVARCHAR(MAX)  NOT NULL,
    created_by      NVARCHAR(64)   NULL,
    created_at      DATETIME2      NOT NULL,
    updated_by      NVARCHAR(64)   NULL,
    updated_at      DATETIME2      NULL,
    row_version     BIGINT         DEFAULT 0 NOT NULL
);
CREATE INDEX ix_runtime_records_collection ON runtime_records (tenant_id, application_id, collection_key);
