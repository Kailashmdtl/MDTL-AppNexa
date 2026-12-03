CREATE TABLE template_templates (
    id             BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    tenant_id      NVARCHAR(64)   DEFAULT 'default' NOT NULL,
    category       NVARCHAR(20)   NOT NULL,
    name           NVARCHAR(150)  NOT NULL,
    description    NVARCHAR(1000) NULL,
    thumbnail_url  NVARCHAR(500)  NULL,
    content        NVARCHAR(MAX)  NOT NULL,
    tags           NVARCHAR(500)  NULL,
    built_in       BIT            DEFAULT 0 NOT NULL,
    created_by     NVARCHAR(64)   NULL,
    created_at     DATETIME2      NOT NULL,
    updated_by     NVARCHAR(64)   NULL,
    updated_at     DATETIME2      NULL,
    row_version    BIGINT         DEFAULT 0 NOT NULL,
    CONSTRAINT uk_template_templates_tenant_name UNIQUE (tenant_id, name)
);
CREATE INDEX ix_template_templates_tenant_category ON template_templates (tenant_id, category);
