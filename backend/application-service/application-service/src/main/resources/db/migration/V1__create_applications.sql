CREATE TABLE applications (
    id           BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    tenant_id    NVARCHAR(64)   DEFAULT 'default' NOT NULL,
    name         NVARCHAR(150)  NOT NULL,
    slug         NVARCHAR(150)  NOT NULL,
    description  NVARCHAR(1000) NULL,
    icon         NVARCHAR(100)  NULL,
    theme_color  NVARCHAR(20)   NULL,
    owner_id     NVARCHAR(64)   NULL,
    created_by   NVARCHAR(64)   NULL,
    created_at   DATETIME2      NOT NULL,
    updated_by   NVARCHAR(64)   NULL,
    updated_at   DATETIME2      NULL,
    row_version  BIGINT         DEFAULT 0 NOT NULL,
    CONSTRAINT uk_applications_tenant_slug UNIQUE (tenant_id, slug)
);
