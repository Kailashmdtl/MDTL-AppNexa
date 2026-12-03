CREATE TABLE designer_custom_components (
    id               BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    tenant_id        NVARCHAR(64)   DEFAULT 'default' NOT NULL,
    name             NVARCHAR(150)  NOT NULL,
    type             NVARCHAR(100)  NOT NULL,
    definition       NVARCHAR(MAX)  NOT NULL,
    created_by       NVARCHAR(64)   NULL,
    created_at       DATETIME2      NOT NULL,
    updated_at       DATETIME2      NULL,
    row_version      BIGINT         DEFAULT 0 NOT NULL
);
CREATE INDEX ix_designer_custom_components_tenant ON designer_custom_components (tenant_id, name);
