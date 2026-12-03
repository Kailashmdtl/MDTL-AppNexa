CREATE TABLE application_comments (
    id              BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    tenant_id       NVARCHAR(64)   DEFAULT 'default' NOT NULL,
    application_id  BIGINT         NOT NULL,
    author_id       NVARCHAR(64)   NOT NULL,
    author_name     NVARCHAR(150)  NULL,
    text            NVARCHAR(2000) NOT NULL,
    created_at      DATETIME2      NOT NULL,
    CONSTRAINT fk_app_comments_application FOREIGN KEY (application_id) REFERENCES applications (id) ON DELETE CASCADE
);
CREATE INDEX ix_app_comments_app ON application_comments (tenant_id, application_id);

CREATE TABLE application_collaborators (
    id              BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    tenant_id       NVARCHAR(64)   DEFAULT 'default' NOT NULL,
    application_id  BIGINT         NOT NULL,
    user_id         NVARCHAR(64)   NOT NULL,
    display_name    NVARCHAR(150)  NULL,
    role            NVARCHAR(20)   DEFAULT 'VIEWER' NOT NULL,
    created_at      DATETIME2      NOT NULL,
    CONSTRAINT uk_app_collaborators_app_user UNIQUE (application_id, user_id),
    CONSTRAINT fk_app_collab_application FOREIGN KEY (application_id) REFERENCES applications (id) ON DELETE CASCADE
);
