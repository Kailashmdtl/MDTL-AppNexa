-- Organizations created through public sign-up. The primary key makes sure one code is claimed only once.
CREATE TABLE identity_organizations (
    tenant_id   NVARCHAR(64)   NOT NULL PRIMARY KEY,
    name        NVARCHAR(150)  NOT NULL,
    created_at  DATETIME2      NOT NULL
);
