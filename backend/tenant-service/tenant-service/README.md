# tenant-service (port 8082)

Manages MDTL AppForge tenants (org settings), workspaces inside a tenant (apps are grouped by workspace)
and workspace members. Layout copied from the reference `application-service`.

## Run
```powershell
$env:APPFORGE_DB_URL = "jdbc:sqlserver://172.29.57.35:1433;databaseName=<your_db>;encrypt=true;trustServerCertificate=true"
$env:APPFORGE_DB_USERNAME = "empro_trainee"
$env:APPFORGE_DB_PASSWORD = "<set yourself, never commit>"
.\mvnw spring-boot:run "-Dspring-boot.run.profiles=local"
```
Swagger UI: http://localhost:8082/swagger-ui.html

Without the `local` profile, set `APPFORGE_JWT_SECRET` (min 32 chars, same value in identity-service).
The JWT `roles` claim becomes `ROLE_x` authorities; all writes on `/api/v1/tenants` require `ADMIN`.

Tables: `tenant_tenants`, `tenant_workspaces`, `tenant_workspace_members` (Flyway history `flyway_history_tenant`).
The tenant `default` is seeded by `V1`. A workspace's `tenantId` is the tenant **code** (the `X-Tenant-Id` value).

## API
| Method | Path | Notes |
|---|---|---|
| GET | /api/v1/tenants?status=&search=&page=&size=&sort=&direction= | paged list |
| GET | /api/v1/tenants/{id} | |
| GET | /api/v1/tenants/code/{code} | lookup by code |
| POST | /api/v1/tenants | ADMIN, 201, code generated from name if empty |
| PUT | /api/v1/tenants/{id} | ADMIN, name/plan/locale/timezone/logoUrl/primaryColor |
| POST | /api/v1/tenants/{id}/suspend | ADMIN, not for `default` |
| POST | /api/v1/tenants/{id}/activate | ADMIN |
| DELETE | /api/v1/tenants/{id} | ADMIN, only without workspaces, not `default` |
| GET | /api/v1/workspaces?search=&page=&size= | `X-Tenant-Id` header (default `default`) |
| GET/PUT/DELETE | /api/v1/workspaces/{id} | delete also removes memberships |
| POST | /api/v1/workspaces | 201; tenant must be ACTIVE; caller becomes ADMIN member |
| GET | /api/v1/workspaces/{id}/members | |
| POST | /api/v1/workspaces/{id}/members | `{"userId":"42","role":"DEVELOPER"}` |
| PATCH | /api/v1/workspaces/{id}/members/{userId} | `{"role":"VIEWER"}` |
| DELETE | /api/v1/workspaces/{id}/members/{userId} | last ADMIN cannot be removed/demoted |

Set `appforge.services.identity.validate-users=true` to check new members exist in identity-service
(`GET /api/v1/users/{id}`, 404 = missing).

## Test
`.\mvnw test` (H2 in SQL Server mode, runs the real Flyway migrations).
