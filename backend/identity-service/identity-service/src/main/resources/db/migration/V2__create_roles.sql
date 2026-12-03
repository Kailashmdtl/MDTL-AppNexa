CREATE TABLE identity_roles (
    id           BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    code         NVARCHAR(50)   NOT NULL,
    description  NVARCHAR(250)  NULL,
    CONSTRAINT uk_identity_roles_code UNIQUE (code)
);

CREATE TABLE identity_user_roles (
    user_id  BIGINT NOT NULL,
    role_id  BIGINT NOT NULL,
    CONSTRAINT pk_identity_user_roles PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_identity_user_roles_user FOREIGN KEY (user_id) REFERENCES identity_users (id) ON DELETE CASCADE,
    CONSTRAINT fk_identity_user_roles_role FOREIGN KEY (role_id) REFERENCES identity_roles (id)
);
