# reporting-service (port 8090)

Reports (query + columns/filters/sort/grouping), report run and CSV/XLSX/PDF export, dashboards with
KPI/BAR/LINE/PIE/TABLE widgets, and the platform audit log. Report data comes from datasource-service
(`POST /api/v1/queries/{id}/execute`) via `client/DatasourceServiceClient` (forwards `Authorization` and `X-Tenant-Id`).
Filtering, sorting, grouping and aggregates (SUM, AVG, COUNT, MIN, MAX) are computed in Java (`service/ReportEngine`).

## Run
```powershell
$env:APPFORGE_DB_URL = "jdbc:sqlserver://172.29.57.35:1433;databaseName=<your_db>;encrypt=true;trustServerCertificate=true"
$env:APPFORGE_DB_USERNAME = "empro_trainee"
$env:APPFORGE_DB_PASSWORD = "<set yourself, never commit>"
$env:APPFORGE_DATASOURCE_URL = "http://localhost:8085"   # optional
.\mvnw spring-boot:run "-Dspring-boot.run.profiles=local"
```
Swagger UI: http://localhost:8090/swagger-ui.html. Without `local`, set `APPFORGE_JWT_SECRET` (min 32 bytes);
the JWT `roles` claim maps to `ROLE_<role>`. Tables are prefixed `reporting_`; Flyway history table `flyway_history_reporting`.

## API (`X-Tenant-Id` header, default `default`)
| Method | Path | Notes |
|---|---|---|
| GET | /api/v1/reports?applicationId=&search=&page=&size=&sort=&direction= | paged list |
| GET/PUT/DELETE | /api/v1/reports/{id} | PUT replaces the definition |
| POST | /api/v1/reports | 201 |
| POST | /api/v1/reports/{id}/run | `{"params":{...}}` overrides default params; returns columns, rows or groups, totals |
| GET/POST | /api/v1/reports/{id}/export?format=csv\|xlsx\|pdf | attachment; POST body `{"params":{...}}` |
| GET | /api/v1/dashboards?applicationId=&search= | paged list |
| GET/PUT/DELETE | /api/v1/dashboards/{id} | |
| POST | /api/v1/dashboards | 201; layout `{"columns":12,"widgets":[...]}` |
| POST | /api/v1/dashboards/{id}/data | data for every widget; one failing widget gets `error`, others still load |
| POST | /api/v1/audit | 201; `{actor, action, entityType, entityId, details, source, occurredAt}` |
| GET | /api/v1/audit?actor=&action=&entityType=&entityId=&from=&to=&page=&size= | newest first, `to` exclusive |

Report body example:
```json
{"applicationId":1,"name":"Sales by region","queryId":12,"defaultParams":{"year":2026},
 "columns":[{"field":"region","label":"Region","format":"TEXT","visible":true,"order":1},
            {"field":"amount","label":"Amount","format":"CURRENCY","order":2}],
 "filters":[{"field":"status","operator":"EQ","value":"CLOSED"}],
 "sort":[{"field":"amount","direction":"desc"}],
 "grouping":{"groupBy":["region"],"aggregates":[{"field":"amount","function":"SUM"},{"function":"COUNT","alias":"orders"}]}}
```
Filter operators: EQ, NE, GT, GE, LT, LE, CONTAINS, STARTS_WITH, IN, IS_NULL, NOT_NULL.
Aggregate keys are `alias` or `<function>_<field>` (e.g. `sum_amount`).

Widget: `{"id":"w1","type":"BAR","title":"Sales","x":0,"y":0,"w":6,"h":4,"reportId":3 | "queryId":12,
"labelField":"region","valueFields":["amount"],"aggregate":"SUM","limit":20,"params":{}}`.
KPI -> `value` (aggregate of `valueField`, COUNT of rows if none); BAR/LINE/PIE -> `labels` + `series`;
TABLE -> `columns` + `rows` (default limit 100). Exactly one of reportId / queryId is required.

## Export safety
CSV follows RFC 4180 (CRLF, quotes doubled) with UTF-8 BOM. Cells starting with `= + - @` (or tab/CR) are prefixed
with `'` to block formula injection; plain numbers such as `-12.50` are left unchanged. XLSX writes only string cells.
Runs above `appforge.reporting.max-rows` (50000) are rejected with 422.

## Test
`.\mvnw test` (H2 in SQL Server mode, runs the real Flyway migrations; datasource-service is mocked).
