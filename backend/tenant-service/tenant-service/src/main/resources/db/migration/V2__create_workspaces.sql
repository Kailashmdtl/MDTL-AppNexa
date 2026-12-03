CREATE TABLE tenant_workspaces (
    id           BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    tenant_id    NVARCHAR(64)   DEFAULT 'default' NOT NULL,
    name         NVARCHAR(150)  NOT NULL,
    slug         NVARCHAR(150)  NOT NULL,
    description  NVARCHAR(1000) NULL,
    created_by   NVARCHAR(64)   NULL,
    created_at   DATETIME2      NOT NULL,
    updated_by   NVARCHAR(64)   NULL,
    updated_at   DATETIME2      NULL,
    row_version  BIGINT         DEFAULT 0 NOT NULL,
    CONSTRAINT uk_tenant_workspaces_tenant_slug UNIQUE (tenant_id, slug)
);

CREATE TABLE tenant_workspace_members (
    id            BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    workspace_id  BIGINT         NOT NULL,
    user_id       NVARCHAR(64)   NOT NULL,
    role          NVARCHAR(20)   DEFAULT 'VIEWER' NOT NULL,
    created_by    NVARCHAR(64)   NULL,
    created_at    DATETIME2      NOT NULL,
    updated_by    NVARCHAR(64)   NULL,
    updated_at    DATETIME2      NULL,
    row_version   BIGINT         DEFAULT 0 NOT NULL,
    CONSTRAINT fk_tenant_members_workspace FOREIGN KEY (workspace_id) REFERENCES tenant_workspaces (id),
    CONSTRAINT uk_tenant_members_workspace_user UNIQUE (workspace_id, user_id)
);

CREATE INDEX ix_tenant_members_user ON tenant_workspace_members (user_id);
