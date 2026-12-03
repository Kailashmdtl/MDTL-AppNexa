CREATE TABLE identity_users (
    id             BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    tenant_id      NVARCHAR(64)   DEFAULT 'default' NOT NULL,
    username       NVARCHAR(100)  NOT NULL,
    email          NVARCHAR(254)  NULL,
    display_name   NVARCHAR(150)  NULL,
    password_hash  NVARCHAR(100)  NOT NULL,
    enabled        BIT            DEFAULT 1 NOT NULL,
    last_login_at  DATETIME2      NULL,
    created_by     NVARCHAR(64)   NULL,
    created_at     DATETIME2      NOT NULL,
    updated_by     NVARCHAR(64)   NULL,
    updated_at     DATETIME2      NULL,
    row_version    BIGINT         DEFAULT 0 NOT NULL,
    CONSTRAINT uk_identity_users_tenant_username UNIQUE (tenant_id, username)
);
