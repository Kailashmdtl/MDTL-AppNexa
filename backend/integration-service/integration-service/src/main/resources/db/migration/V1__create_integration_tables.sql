CREATE TABLE integration_webhooks (
    id              BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    tenant_id       NVARCHAR(64)   DEFAULT 'default' NOT NULL,
    application_id  BIGINT         NOT NULL,
    name            NVARCHAR(150)  NOT NULL,
    target_url      NVARCHAR(2000) NOT NULL,
    events          NVARCHAR(2000) NOT NULL,
    headers_json    NVARCHAR(4000) NULL,
    secret_enc      NVARCHAR(1000) NULL,
    enabled         BIT            DEFAULT 1 NOT NULL,
    created_by      NVARCHAR(64)   NULL,
    created_at      DATETIME2      NOT NULL,
    updated_by      NVARCHAR(64)   NULL,
    updated_at      DATETIME2      NULL,
    row_version     BIGINT         DEFAULT 0 NOT NULL
);
CREATE INDEX ix_integration_webhooks_app ON integration_webhooks (tenant_id, application_id);

CREATE TABLE integration_webhook_deliveries (
    id            BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    tenant_id     NVARCHAR(64)   NOT NULL,
    webhook_id    BIGINT         NOT NULL,
    delivery_id   NVARCHAR(36)   NOT NULL,
    event         NVARCHAR(150)  NOT NULL,
    attempt       INT            NOT NULL,
    status_code   INT            NULL,
    success       BIT            DEFAULT 0 NOT NULL,
    duration_ms   BIGINT         NOT NULL,
    error         NVARCHAR(1000) NULL,
    created_at    DATETIME2      NOT NULL
);
CREATE INDEX ix_integration_deliveries_webhook ON integration_webhook_deliveries (webhook_id, created_at);

CREATE TABLE integration_incoming_hooks (
    id              BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    tenant_id       NVARCHAR(64)   NOT NULL,
    application_id  BIGINT         NOT NULL,
    name            NVARCHAR(150)  NOT NULL,
    token_hash      NVARCHAR(64)   NOT NULL,
    enabled         BIT            DEFAULT 1 NOT NULL,
    created_by      NVARCHAR(64)   NULL,
    created_at      DATETIME2      NOT NULL,
    CONSTRAINT uk_integration_incoming_token UNIQUE (token_hash)
);

CREATE TABLE integration_incoming_events (
    id              BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    tenant_id       NVARCHAR(64)   NOT NULL,
    hook_id         BIGINT         NOT NULL,
    application_id  BIGINT         NOT NULL,
    content_type    NVARCHAR(200)  NULL,
    payload         NVARCHAR(MAX)  NULL,
    source_ip       NVARCHAR(64)   NULL,
    received_at     DATETIME2      NOT NULL
);
CREATE INDEX ix_integration_incoming_events_hook ON integration_incoming_events (hook_id, received_at);

CREATE TABLE integration_email_templates (
    id              BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    tenant_id       NVARCHAR(64)   NOT NULL,
    application_id  BIGINT         NULL,
    name            NVARCHAR(150)  NOT NULL,
    subject         NVARCHAR(500)  NOT NULL,
    body            NVARCHAR(MAX)  NOT NULL,
    created_by      NVARCHAR(64)   NULL,
    created_at      DATETIME2      NOT NULL,
    updated_by      NVARCHAR(64)   NULL,
    updated_at      DATETIME2      NULL,
    row_version     BIGINT         DEFAULT 0 NOT NULL,
    CONSTRAINT uk_integration_email_templates_name UNIQUE (tenant_id, name)
);

CREATE TABLE integration_email_logs (
    id            BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    tenant_id     NVARCHAR(64)   NOT NULL,
    template_id   BIGINT         NULL,
    recipients    NVARCHAR(4000) NOT NULL,
    subject       NVARCHAR(500)  NOT NULL,
    status        NVARCHAR(20)   NOT NULL,
    error         NVARCHAR(1000) NULL,
    created_by    NVARCHAR(64)   NULL,
    created_at    DATETIME2      NOT NULL,
    sent_at       DATETIME2      NULL
);

CREATE TABLE integration_connectors (
    id              BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    tenant_id       NVARCHAR(64)   NOT NULL,
    application_id  BIGINT         NULL,
    name            NVARCHAR(150)  NOT NULL,
    base_url        NVARCHAR(2000) NOT NULL,
    auth_type       NVARCHAR(20)   NOT NULL,
    auth_header     NVARCHAR(100)  NULL,
    username        NVARCHAR(200)  NULL,
    secret_enc      NVARCHAR(2000) NULL,
    created_by      NVARCHAR(64)   NULL,
    created_at      DATETIME2      NOT NULL,
    updated_by      NVARCHAR(64)   NULL,
    updated_at      DATETIME2      NULL,
    row_version     BIGINT         DEFAULT 0 NOT NULL,
    CONSTRAINT uk_integration_connectors_name UNIQUE (tenant_id, name)
);
