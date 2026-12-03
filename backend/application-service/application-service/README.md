# application-service (port 8083)

Manages MDTL AppForge applications: create, list/search, update, publish, archive, delete.
This is the **reference service**: every other service copies this layout.

## Run
```powershell
$env:APPFORGE_DB_URL = "jdbc:sqlserver://172.29.57.35:1433;databaseName=<your_db>;encrypt=true;trustServerCertificate=true"
$env:APPFORGE_DB_USERNAME = "empro_trainee"
$env:APPFORGE_DB_PASSWORD = "<set yourself, never commit>"
.\mvnw spring-boot:run "-Dspring-boot.run.profiles=local"
```
Swagger UI: http://localhost:8083/swagger-ui.html

Without the `local` profile, set `APPFORGE_JWT_SECRET` (min 32 chars, same value in identity-service).

## API (`X-Tenant-Id` header, default `default`)
| Method | Path | Notes |
|---|---|---|
| GET | /api/v1/applications?status=&folder=&search=&page=&size=&sort=&direction= | paged list |
| GET | /api/v1/applications/{id} | |
| POST | /api/v1/applications | 201, status DRAFT, slug generated if empty |
| PUT | /api/v1/applications/{id} | not allowed when ARCHIVED |
| PATCH | /api/v1/applications/{id}/status | `{"status":"ARCHIVED"}` |
| POST | /api/v1/applications/{id}/publish | re-publish increments version |
| DELETE | /api/v1/applications/{id} | not allowed when PUBLISHED |
| POST | /api/v1/applications/{id}/duplicate | 201; new DRAFT named `<name> Copy`, unique slug |
| PATCH | /api/v1/applications/{id}/requirements | `{"requirements":"..."}`; not allowed when ARCHIVED |
| GET / POST | /api/v1/applications/{id}/comments | POST `{text}` (max 2000); author = current user (JWT `sub`, name = `username` claim) |
| DELETE | /api/v1/applications/{id}/comments/{commentId} | author or ADMIN only (403 otherwise) |
| GET / POST | /api/v1/applications/{id}/collaborators | POST `{userId, displayName, role: OWNER/EDITOR/VIEWER}`; 409 if user already added |
| DELETE | /api/v1/applications/{id}/collaborators/{collabId} | |

Application create/update/response also carry `category` (default `Custom`), `targetUsers`, `environment` (DEVELOPMENT/TEST/PRODUCTION, default DEVELOPMENT), `folder` (default `My applications`), `brand`, `requirements`, `template` (V3). On update a null value keeps the stored value.
Comments: `{id, applicationId, authorId, authorName, text, createdAt}`. Collaborators: `{id, applicationId, userId, displayName, role, createdAt}` (V4).

Status flow: DRAFT -> PUBLISHED / ARCHIVED, PUBLISHED -> DRAFT / ARCHIVED, ARCHIVED -> DRAFT.

## Test
`.\mvnw test` (H2 in SQL Server mode, runs the real Flyway migrations).
