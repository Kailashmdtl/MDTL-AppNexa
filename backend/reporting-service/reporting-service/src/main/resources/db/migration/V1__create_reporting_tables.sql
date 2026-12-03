CREATE TABLE reporting_reports (
    id                  BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    tenant_id           NVARCHAR(64)   DEFAULT 'default' NOT NULL,
    application_id      BIGINT         NOT NULL,
    name                NVARCHAR(150)  NOT NULL,
    description         NVARCHAR(1000) NULL,
    query_id            BIGINT         NOT NULL,
    default_params_json NVARCHAR(MAX)  NULL,
    definition_json     NVARCHAR(MAX)  NULL,
    created_by          NVARCHAR(64)   NULL,
    created_at          DATETIME2      NOT NULL,
    updated_by          NVARCHAR(64)   NULL,
    updated_at          DATETIME2      NULL,
    row_version         BIGINT         DEFAULT 0 NOT NULL,
    CONSTRAINT uk_reporting_reports_app_name UNIQUE (tenant_id, application_id, name)
);
CREATE INDEX ix_reporting_reports_tenant_app ON reporting_reports (tenant_id, application_id);

CREATE TABLE reporting_dashboards (
    id             BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    tenant_id      NVARCHAR(64)   DEFAULT 'default' NOT NULL,
    application_id BIGINT         NOT NULL,
    name           NVARCHAR(150)  NOT NULL,
    description    NVARCHAR(1000) NULL,
    layout_json    NVARCHAR(MAX)  NULL,
    created_by     NVARCHAR(64)   NULL,
    created_at     DATETIME2      NOT NULL,
    updated_by     NVARCHAR(64)   NULL,
    updated_at     DATETIME2      NULL,
    row_version    BIGINT         DEFAULT 0 NOT NULL,
    CONSTRAINT uk_reporting_dashboards_app_name UNIQUE (tenant_id, application_id, name)
);
CREATE INDEX ix_reporting_dashboards_tenant_app ON reporting_dashboards (tenant_id, application_id);

CREATE TABLE reporting_audit_log (
    id           BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    tenant_id    NVARCHAR(64)   DEFAULT 'default' NOT NULL,
    actor        NVARCHAR(64)   NOT NULL,
    action       NVARCHAR(100)  NOT NULL,
    entity_type  NVARCHAR(100)  NOT NULL,
    entity_id    NVARCHAR(100)  NULL,
    details_json NVARCHAR(MAX)  NULL,
    source       NVARCHAR(64)   NULL,
    occurred_at  DATETIME2      NOT NULL,
    created_at   DATETIME2      NOT NULL
);
CREATE INDEX ix_reporting_audit_tenant_time ON reporting_audit_log (tenant_id, occurred_at);
CREATE INDEX ix_reporting_audit_entity ON reporting_audit_log (tenant_id, entity_type, entity_id);
