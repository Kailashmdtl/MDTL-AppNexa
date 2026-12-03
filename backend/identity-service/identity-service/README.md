# identity-service (port 8081)

Users, roles, login and JWT issue for MDTL AppForge. Layout copied from `application-service`.

## Run
```powershell
$env:APPFORGE_DB_URL = "jdbc:sqlserver://172.29.57.35:1433;databaseName=<your_db>;encrypt=true;trustServerCertificate=true"
$env:APPFORGE_DB_USERNAME = "empro_trainee"
$env:APPFORGE_DB_PASSWORD = "<set yourself, never commit>"
$env:APPFORGE_JWT_SECRET  = "<min 32 chars, same value in every service>"
$env:APPFORGE_ADMIN_PASSWORD = "<first admin password, only needed once>"
.\mvnw spring-boot:run "-Dspring-boot.run.profiles=local"
```
Swagger UI: http://localhost:8081/swagger-ui.html

- Without the `local` profile `APPFORGE_JWT_SECRET` (>= 32 bytes) is mandatory, startup fails otherwise.
- With `local` and no secret, a random signing key is generated at startup (warning logged); tokens then
  die on restart and other services cannot verify them.
- Bootstrap: if tenant `default` has no users and `APPFORGE_ADMIN_PASSWORD` is set, user `admin` (role ADMIN)
  is created. Otherwise a log line explains how.
- Token lifetime: `APPFORGE_TOKEN_TTL_MINUTES` (default 480).

## JWT (HS256, signed with APPFORGE_JWT_SECRET)
| Claim | Value |
|---|---|
| `sub` | user id (string, e.g. `"42"`) |
| `username` | login name |
| `tenant` | tenant id |
| `roles` | list, e.g. `["ADMIN"]` -> authorities `ROLE_ADMIN` |
| `iss` | `appforge-identity` |
| `iat`, `exp` | issued / expiry |

## API (`X-Tenant-Id` header, default `default`)
| Method | Path | Notes |
|---|---|---|
| POST | /api/v1/auth/login | public; `{username,password}` -> `{accessToken, tokenType:"Bearer", expiresIn, user}` |
| GET | /api/v1/auth/me | user of the bearer token (tenant from token) |
| PUT | /api/v1/auth/me/password | `{currentPassword,newPassword}`, 204 |
| GET | /api/v1/users?enabled=&search=&page=&size=&sort=&direction= | paged list |
| GET | /api/v1/users/{id} | 404 when missing |
| POST | /api/v1/users | ADMIN; 201; roles default `VIEWER` |
| PUT | /api/v1/users/{id} | ADMIN; email, displayName |
| PATCH | /api/v1/users/{id}/enabled | ADMIN; `{"enabled":false}` (not yourself) |
| PUT | /api/v1/users/{id}/roles | ADMIN; `{"roles":["DEVELOPER"]}` replaces roles |
| PUT | /api/v1/users/{id}/password | ADMIN; `{"newPassword":"..."}`, 204 |
| GET | /api/v1/roles | ADMIN, DEVELOPER, DESIGNER, VIEWER |

Password rules: 8-72 characters, at least one letter and one digit. Stored as BCrypt.

## Tables
`identity_users`, `identity_roles` (seeded by V3), `identity_user_roles`; Flyway history `flyway_history_identity`.

## Test
`.\mvnw test` (H2 in SQL Server mode, runs the real Flyway migrations).
