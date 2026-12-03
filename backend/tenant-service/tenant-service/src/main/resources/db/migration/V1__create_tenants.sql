CREATE TABLE tenant_tenants (
    id              BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    code            NVARCHAR(64)   NOT NULL,
    name            NVARCHAR(150)  NOT NULL,
    status          NVARCHAR(20)   DEFAULT 'ACTIVE' NOT NULL,
    plan_name       NVARCHAR(50)   DEFAULT 'FREE' NOT NULL,
    default_locale  NVARCHAR(20)   DEFAULT 'en-US' NOT NULL,
    timezone        NVARCHAR(64)   DEFAULT 'UTC' NOT NULL,
    logo_url        NVARCHAR(500)  NULL,
    primary_color   NVARCHAR(20)   NULL,
    created_by      NVARCHAR(64)   NULL,
    created_at      DATETIME2      NOT NULL,
    updated_by      NVARCHAR(64)   NULL,
    updated_at      DATETIME2      NULL,
    row_version     BIGINT         DEFAULT 0 NOT NULL,
    CONSTRAINT uk_tenant_tenants_code UNIQUE (code)
);

INSERT INTO tenant_tenants (code, name, status, plan_name, default_locale, timezone, primary_color, created_by, created_at)
VALUES ('default', 'Default Tenant', 'ACTIVE', 'FREE', 'en-US', 'UTC', '#1E88E5', 'system', CURRENT_TIMESTAMP);
