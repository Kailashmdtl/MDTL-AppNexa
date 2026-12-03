# runtime-service (port 8087)

Serves published MDTL AppForge apps (immutable deployment snapshots), stores app data (generic
records per collection, e.g. form submissions) and proxies datasource queries for the runtime viewer.
Layout copied from `application-service`.

## Run
```powershell
$env:APPFORGE_DB_URL = "jdbc:sqlserver://172.29.57.35:1433;databaseName=<your_db>;encrypt=true;trustServerCertificate=true"
$env:APPFORGE_DB_USERNAME = "empro_trainee"
$env:APPFORGE_DB_PASSWORD = "<set yourself, never commit>"
.\mvnw spring-boot:run "-Dspring-boot.run.profiles=local"
```
Swagger UI: http://localhost:8087/swagger-ui.html

Without the `local` profile, set `APPFORGE_JWT_SECRET` (min 32 chars, same value in identity-service).
JWT claim `roles` is mapped to `ROLE_x` authorities.

Other services (`appforge.services.<name>.url`, env vars `APPFORGE_APPLICATION_URL`, `APPFORGE_DESIGNER_URL`,
`APPFORGE_DATASOURCE_URL`, `APPFORGE_WORKFLOW_URL`). The caller's `Authorization` and `X-Tenant-Id` headers are forwarded.
Rule evaluation on records can be switched off with `appforge.rules.enabled=false` (`APPFORGE_RULES_ENABLED`).

## API (`X-Tenant-Id` header, default `default`), base `/api/v1/runtime/apps`
| Method | Path | Notes |
|---|---|---|
| POST | /{applicationId}/deployments | 201; optional body `{name, environment (DEVELOPMENT/TEST/PRODUCTION, default DEVELOPMENT), notes}`; app must be PUBLISHED; snapshot = app + pages; becomes active. Responses include `name, environment, notes` (V2) |
| GET | /{applicationId}/deployments?page=&size= | newest first, without snapshot |
| GET | /{applicationId}/deployments/{deploymentId} | with snapshot |
| POST | /{applicationId}/deployments/{deploymentId}/rollback | makes that deployment active |
| GET | /by-slug/{slug} | active deployment (what the runtime viewer loads); 404 if none |
| GET | /{applicationId}/collections/{key}/records?field=&value=&page=&size=&sort=&direction= | paged; optional filter on a top-level JSON field |
| GET | /{applicationId}/collections/{key}/records/{id} | |
| POST | /{applicationId}/collections/{key}/records?trigger=ON_CREATE\|ON_SUBMIT | body `{"data":{...}}`; 201 |
| PUT | /{applicationId}/collections/{key}/records/{id} | body `{"data":{...},"version":n}` (version optional, 409 on mismatch); trigger ON_UPDATE |
| DELETE | /{applicationId}/collections/{key}/records/{id} | 204 |
| POST | /{applicationId}/queries/{queryId}/run | body `{"params":{...}}`, forwarded to datasource-service |

Rules: on create/update, `POST workflow-service /api/v1/rules/evaluate {applicationId, trigger, key, data}`.
`valid=false` -> 422 `ApiError` with `fieldErrors` (`{field: message}`, or `rule[i]` for plain errors);
otherwise `updatedData` (if present) is stored and `actionsToRun` is returned in the record response.
Remote service down -> 503.

JSON filter: data is stored as compact JSON in `NVARCHAR(MAX)`, so `field=value` matches with LIKE on
`"field":"value"` or `"field":value` (portable to H2; numeric matches are prefix matches, e.g. 3 also matches 30).

## CMS, site members and public sites (Phase W1)
Deployment snapshot now = `{deploymentVersion, capturedAt, application, pages, site, collections, forms}`
(site from designer-service `GET /api/v1/designer/sites/by-app/{id}`, forms = forms referenced by `props.formId`).

| Method | Path | Notes |
|---|---|---|
| GET/POST | /api/v1/runtime/apps/{appId}/cms/collections | body `{key, name, fields:[{key,label,type,required,unique}], permissions:{read,write}, slugField}`; types TEXT, RICH_TEXT, NUMBER, BOOLEAN, DATE, IMAGE, URL, REFERENCE, TAGS; read ANYONE/MEMBERS/ADMIN (default ANYONE), write ADMIN/MEMBERS/ANYONE (default ADMIN) |
| GET/PUT/DELETE | /api/v1/runtime/apps/{appId}/cms/collections/{key} | DELETE keeps records |
| GET | /api/v1/runtime/apps/{appId}/members?search=&page=&size= | paged members `{id, appId, email, displayName, status, roles, createdAt, lastLoginAt}` |
| PATCH | /api/v1/runtime/apps/{appId}/members/{id}/status | `{status: PENDING|ACTIVE|BLOCKED}` |
| GET | /api/v1/public/sites/{slug} | `{applicationId, slug, deploymentId, version, deployedAt, site, snapshot}`; ACTIVE deployment only |
| GET | /api/v1/public/sites/{slug}/collections/{key}/items?filter=field:value&sort=field\|-field\|field,desc&page=&size= | `PageResponse<{id, data, createdAt, updatedAt}>` |
| GET | /api/v1/public/sites/{slug}/collections/{key}/items/by-slug/{itemSlug} | uses `slugField` (default `slug`) |
| POST | /api/v1/public/sites/{slug}/members/signup | `{email, password (8-128), displayName}` -> 201 `{token, tokenType, expiresAt, member}` |
| POST | /api/v1/public/sites/{slug}/members/login | `{email, password}` -> `{token, tokenType, expiresAt, member}` |
| GET/POST | /api/v1/public/sites/{slug}/members/me | `Authorization: Bearer <member token>` |
| POST | /api/v1/public/sites/{slug}/forms/{formKey}/submit | `{data}` -> 201 record; rules run with ON_SUBMIT |

Rules enforced on the server:
- Records of a collection with a schema are validated (types, required, unique): 422 `fieldErrors`.
- Public reads need a schema (404 otherwise): read ADMIN gives 403, MEMBERS needs an ACTIVE member token (401/403). Form submit into a collection with write ADMIN gives 403, MEMBERS needs a token.
- Without a member token, pages with `settings.memberOnly`/`settings.membersOnly` come back with `layout: null, locked: true`, and `memberContainer` children are stripped (header, footer and pages).
- Member JWT: HS256 with `APPFORGE_JWT_SECRET` (min 32 bytes; random dev key only with `appforge.security.dev-random-secret=true`, set in local and tests), `sub`=member id, `aud`=`site:<appId>`, `typ=member`, `tenant`, `email`, `roles`, 7 days. The platform decoder rejects member tokens, and Spring Security ignores the Authorization header under `/api/v1/public/**` (permitAll).
- Signup and login are limited to 10 per minute per client IP (`APPFORGE_PUBLIC_RATE_LIMIT`, in memory, per instance): 429 `ApiError` with `Retry-After: 60`.

## Blog (Phase W2, on CMS collections; no new tables, no V4 migration)
| Method | Path | Notes |
|---|---|---|
| POST | /api/v1/runtime/apps/{appId}/blog/setup | idempotent; creates missing `posts` (title, slug unique, excerpt, coverImage IMAGE, body RICH_TEXT, category REFERENCE, tags TAGS, author, publishedAt DATE, status TEXT; read ANYONE, write ADMIN), `categories` (name, slug unique; read ANYONE, write ADMIN), `comments` (postSlug, authorName, body, approved BOOLEAN; read ANYONE, write MEMBERS). Existing collections are never changed. Returns `{created:[keys], existing:[keys], collections:[CollectionResponse]}` |
| GET | /api/v1/runtime/apps/{appId}/blog/comments?approved=&postSlug=&page=&size= | `PageResponse<RecordResponse>`, newest first; 404 if the blog is not set up |
| PATCH | /api/v1/runtime/apps/{appId}/blog/comments/{id} | `{approved: true\|false}` (required) -> RecordResponse |
| DELETE | /api/v1/runtime/apps/{appId}/blog/comments/{id} | 204 |
| POST | /api/v1/public/sites/{slug}/blog/posts/{postSlug}/comments | member token required (401/403); `{body}` (not blank, max 2000) -> 201 `{id, data:{postSlug, authorName, body, approved:false}, createdAt, updatedAt}`; authorName = member displayName (fallback `Member`); post must exist and be published (404 otherwise) |
| GET | /api/v1/public/sites/{slug}/blog/rss.xml | RSS 2.0, `application/rss+xml;charset=UTF-8`, latest 20 published posts by publishedAt (fallback createdAt); all text XML-escaped, invalid XML chars dropped; description = excerpt (body is not included) |

- Posts and comments are read through the normal public items endpoints. For `posts` (with a `status` field) only
  `status=published` and for `comments` (with an `approved` field) only `approved=true` are returned, also on
  `by-slug`. The caller's `filter` is applied on top and cannot override this. Other collections are unaffected.
- Comments are created only through the dedicated endpoint: `POST .../forms/comments/submit` into the blog comments
  collection returns 403 (so `approved`/`authorName` cannot be forged).
- RSS links: `appforge.public-site.base-url` (env `APPFORGE_PUBLIC_SITE_BASE_URL`, default
  `http://localhost:4200/site/{slug}`; `{slug}` is replaced) + `/blog/{postSlug}`.

## Tables (Flyway history `flyway_history_runtime`)
`runtime_deployments`, `runtime_records`, `runtime_collections` (V3; key column is `collection_key`), `runtime_site_members` (V3).

## Test
`.\mvnw test` (H2 in SQL Server mode, runs the real Flyway migrations; other services are mocked).
