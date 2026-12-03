CREATE TABLE workflow_rules (
    id              BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    tenant_id       NVARCHAR(64)   DEFAULT 'default' NOT NULL,
    application_id  BIGINT         NOT NULL,
    name            NVARCHAR(150)  NOT NULL,
    description     NVARCHAR(1000) NULL,
    trigger_type    NVARCHAR(20)   NOT NULL,
    entity_key      NVARCHAR(150)  NOT NULL,
    condition_expr  NVARCHAR(2000) NULL,
    actions_json    NVARCHAR(MAX)  NOT NULL,
    priority        INT            DEFAULT 100 NOT NULL,
    enabled         BIT            DEFAULT 1 NOT NULL,
    created_by      NVARCHAR(64)   NULL,
    created_at      DATETIME2      NOT NULL,
    updated_by      NVARCHAR(64)   NULL,
    updated_at      DATETIME2      NULL,
    row_version     BIGINT         DEFAULT 0 NOT NULL
);
CREATE INDEX ix_workflow_rules_lookup ON workflow_rules (tenant_id, application_id, trigger_type, entity_key);

CREATE TABLE workflow_definitions (
    id              BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    tenant_id       NVARCHAR(64)   DEFAULT 'default' NOT NULL,
    application_id  BIGINT         NOT NULL,
    name            NVARCHAR(150)  NOT NULL,
    description     NVARCHAR(1000) NULL,
    entity_key      NVARCHAR(150)  NULL,
    steps_json      NVARCHAR(MAX)  NOT NULL,
    version         INT            DEFAULT 1 NOT NULL,
    active          BIT            DEFAULT 1 NOT NULL,
    created_by      NVARCHAR(64)   NULL,
    created_at      DATETIME2      NOT NULL,
    updated_by      NVARCHAR(64)   NULL,
    updated_at      DATETIME2      NULL,
    row_version     BIGINT         DEFAULT 0 NOT NULL
);
CREATE INDEX ix_workflow_definitions_app ON workflow_definitions (tenant_id, application_id);

CREATE TABLE workflow_instances (
    id                  BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    tenant_id           NVARCHAR(64)   DEFAULT 'default' NOT NULL,
    definition_id       BIGINT         NOT NULL,
    definition_version  INT            NOT NULL,
    application_id      BIGINT         NOT NULL,
    record_ref          NVARCHAR(200)  NOT NULL,
    data_json           NVARCHAR(MAX)  NULL,
    steps_json          NVARCHAR(MAX)  NOT NULL,
    current_step        NVARCHAR(100)  NULL,
    approver_role       NVARCHAR(64)   NULL,
    approver_user_id    NVARCHAR(64)   NULL,
    status              NVARCHAR(20)   NOT NULL,
    started_by          NVARCHAR(64)   NULL,
    started_at          DATETIME2      NOT NULL,
    completed_at        DATETIME2      NULL,
    updated_at          DATETIME2      NULL,
    row_version         BIGINT         DEFAULT 0 NOT NULL,
    CONSTRAINT fk_workflow_instances_definition FOREIGN KEY (definition_id) REFERENCES workflow_definitions (id)
);
CREATE INDEX ix_workflow_instances_pending ON workflow_instances (tenant_id, status, approver_user_id, approver_role);

CREATE TABLE workflow_instance_history (
    id           BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    instance_id  BIGINT         NOT NULL,
    step_name    NVARCHAR(100)  NULL,
    actor        NVARCHAR(64)   NOT NULL,
    decision     NVARCHAR(20)   NOT NULL,
    comment      NVARCHAR(2000) NULL,
    acted_at     DATETIME2      NOT NULL,
    CONSTRAINT fk_workflow_history_instance FOREIGN KEY (instance_id) REFERENCES workflow_instances (id)
);
CREATE INDEX ix_workflow_history_instance ON workflow_instance_history (instance_id);
