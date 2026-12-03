# datasource-service (port 8085)

Appsmith-style datasources (SQL Server, PostgreSQL, MySQL, REST API) and parameterised queries
bound to an application. Copies the layout of `application-service`.

## Run
```powershell
$env:APPFORGE_DB_URL = "jdbc:sqlserver://172.29.57.35:1433;databaseName=<your_db>;encrypt=true;trustServerCertificate=true"
$env:APPFORGE_DB_USERNAME = "empro_trainee"
$env:APPFORGE_DB_PASSWORD = "<set yourself, never commit>"
# base64 of 32 random bytes; generate once and keep it stable (changing it makes stored secrets unreadable)
$env:APPFORGE_ENCRYPTION_KEY = [Convert]::ToBase64String((1..32 | ForEach-Object { Get-Random -Maximum 256 }))
.\mvnw spring-boot:run "-Dspring-boot.run.profiles=local"
```
Swagger UI: http://localhost:8085/swagger-ui.html

Without the `local` profile, set `APPFORGE_JWT_SECRET` (min 32 chars, same value as identity-service).
JWT claim `roles` is mapped to `ROLE_<role>` authorities.

| Env var | Purpose |
|---|---|
| `APPFORGE_DB_URL` / `_USERNAME` / `_PASSWORD` | platform DB (tables `datasource_*`, Flyway table `flyway_history_datasource`) |
| `APPFORGE_JWT_SECRET` | HS256 key |
| `APPFORGE_ENCRYPTION_KEY` | AES-256-GCM key for datasource secrets; required when a secret is saved or used (503 otherwise) |
| `APPFORGE_CORS_ORIGINS` | allowed origins |

## API (`X-Tenant-Id` header, default `default`)
| Method | Path | Notes |
|---|---|---|
| GET | /api/v1/datasources?type=&search=&page=&size=&sort=&direction= | paged |
| GET | /api/v1/datasources/{id} | secret shown as `******` |
| POST | /api/v1/datasources | 201 |
| PUT | /api/v1/datasources/{id} | `secret`: null or `******` keeps, `""` clears |
| DELETE | /api/v1/datasources/{id} | 422 while queries use it |
| POST | /api/v1/datasources/{id}/test | `{success, message, durationMs}` |
| GET | /api/v1/datasources/{id}/schema | `{tables:[{schema,name,type,columns:[{name,type,size,nullable}]}]}` |
| GET | /api/v1/queries?applicationId=&datasourceId= | paged |
| GET / PUT / DELETE | /api/v1/queries/{id} | |
| POST | /api/v1/queries | 201 |
| POST | /api/v1/queries/{id}/execute | `{params:{..}, limit?}` -> `{columns, rows, rowCount, durationMs, truncated}` |

Datasource body:
```json
{"name":"HR","type":"SQLSERVER","host":"db.local","port":1433,"databaseName":"hr","username":"app",
 "extraParams":"encrypt=true;trustServerCertificate=true","secret":"<password>","readOnly":true}
{"name":"CRM","type":"REST_API","baseUrl":"https://api.example.com","headers":{"Accept":"application/json"},
 "secretHeader":"X-Api-Key","secret":"<api key>"}
```
Query body:
```json
{"datasourceId":1,"applicationId":7,"name":"getEmployees",
 "sql":"select * from employees where dept = {{dept}} and salary > {{minSalary}}",
 "parameters":[{"name":"dept","type":"string","required":true},{"name":"minSalary","type":"number","defaultValue":0}],
 "runOnPageLoad":true,"timeoutSeconds":30}
{"datasourceId":2,"applicationId":7,"name":"customers",
 "rest":{"method":"GET","path":"/customers?city={{city}}","headers":{},"body":null}}
```

## Execution rules
- SQL: `{{name}}` -> `?` and bound with `PreparedStatement` (never concatenated). Placeholders inside string
  literals / comments are ignored. Row limit default 1000, max 10000 (`truncated` tells if more rows existed);
  `setQueryTimeout(timeoutSeconds)`; connect timeout `appforge.datasource.connect-timeout-seconds` (5).
- `readOnly` datasource: only one `SELECT`/`WITH` statement without write keywords; the JDBC connection is
  also set read-only. Use a read-only DB login as well - the keyword check is a guard, not a sandbox.
- REST: `{{name}}` is URL-encoded in the path/query, JSON-escaped in the body, raw in headers. The secret is
  sent in `secretHeader` (default `Authorization`). JSON array -> rows; object -> one row.
- `H2` type is internal for tests only (`appforge.datasource.allow-h2=true` in test config).

## Test
`.\mvnw test` (H2 in SQL Server mode, real Flyway migrations, a second H2 DB used as the target datasource,
a JDK HTTP server as REST target, random encryption key per run).
