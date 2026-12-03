-- Fields and relations are stored as JSON arrays; the generator reads the whole model for an application at once.
CREATE TABLE template_entity_models (
    id              BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    tenant_id       NVARCHAR(64)   DEFAULT 'default' NOT NULL,
    application_id  BIGINT         NOT NULL,
    name            NVARCHAR(64)   NOT NULL,
    table_name      NVARCHAR(128)  NOT NULL,
    description     NVARCHAR(1000) NULL,
    fields_json     NVARCHAR(MAX)  NOT NULL,
    relations_json  NVARCHAR(MAX)  NOT NULL,
    created_by      NVARCHAR(64)   NULL,
    created_at      DATETIME2      NOT NULL,
    updated_by      NVARCHAR(64)   NULL,
    updated_at      DATETIME2      NULL,
    row_version     BIGINT         DEFAULT 0 NOT NULL,
    CONSTRAINT uk_template_entity_models_app_name UNIQUE (tenant_id, application_id, name),
    CONSTRAINT uk_template_entity_models_app_table UNIQUE (tenant_id, application_id, table_name)
);
CREATE INDEX ix_template_entity_models_app ON template_entity_models (tenant_id, application_id);
