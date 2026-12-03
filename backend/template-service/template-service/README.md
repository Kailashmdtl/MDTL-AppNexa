# template-service (port 8088)

App/page/form templates and a JHipster-like entity designer and code generator for MDTL AppForge.
Layout copied from `application-service`.

## Run
```powershell
$env:APPFORGE_DB_URL = "jdbc:sqlserver://172.29.57.35:1433;databaseName=<your_db>;encrypt=true;trustServerCertificate=true"
$env:APPFORGE_DB_USERNAME = "<user>"
$env:APPFORGE_DB_PASSWORD = "<set yourself, never commit>"
.\mvnw spring-boot:run "-Dspring-boot.run.profiles=local"
```
Swagger UI: http://localhost:8088/swagger-ui.html. Without the `local` profile, set `APPFORGE_JWT_SECRET`
(HS256, min 32 bytes; claims `sub`, `username`, `tenant`, `roles` -> `ROLE_x`).
Tables are prefixed `template_`; Flyway history table `flyway_history_template`.

## API (`X-Tenant-Id` header, default `default`)
| Method | Path | Notes |
|---|---|---|
| GET | /api/v1/templates?category=&builtIn=&search=&page=&size=&sort=&direction= | own + built-in |
| GET/PUT/DELETE | /api/v1/templates/{id} | built-ins are read-only (422) |
| POST | /api/v1/templates | `content` is any JSON with `{{placeholders}}` |
| POST | /api/v1/templates/{id}/instantiate | `{"values":{"title":"Employees"}}` -> content with placeholders replaced, `unresolved` list |
| GET | /api/v1/entity-models?applicationId= | |
| GET/PUT/DELETE | /api/v1/entity-models/{id} | |
| POST | /api/v1/entity-models | fields (STRING, TEXT, INTEGER, LONG, DECIMAL, BOOLEAN, DATE, DATETIME, ENUM), relations |
| POST | /api/v1/entity-models/import-jdl | `{"applicationId":1,"jdl":"..."}`, all or nothing, 201 |
| GET | /api/v1/generator/apps/{applicationId}/preview | file list with content |
| GET | /api/v1/generator/apps/{applicationId}/download | zip `app-{id}/...` |

Built-in templates (migration V3): CRUD List Page, Login Page, Leave Request Form, Dashboard Page.

## Name rules
Entity `^[A-Z][A-Za-z0-9]*$`, field/relation `^[a-z][A-Za-z0-9]*$`, table `^[a-z][a-z0-9_]*$`, enum values
`UPPER_CASE`. Java keywords and SQL Server reserved words (e.g. `Order`, `User`, `select`) are rejected; `id` is generated.

## JDL subset
```
// comments and /* block comments */
entity Employee (employees) {
  name String required maxlength(100) minlength(2) pattern(/^[A-Za-z ]+$/)
  salary BigDecimal min(0) max(1000000)
  status Status required
}
enum Status { ACTIVE, LEFT }
relationship ManyToOne { Employee{department required} to Department }
relationship OneToMany { Department{employees} to Employee{department} }
relationship ManyToMany { Employee{skills} to Skill }
```
Types: String, UUID, TextBlob, Integer, Long, BigDecimal/Float/Double, Boolean, LocalDate, Instant/ZonedDateTime/LocalDateTime,
or a declared enum. Validations: required, unique, min, max, minlength, maxlength, pattern(/re/ or "re").
Relationship types: OneToOne, OneToMany, ManyToOne, ManyToMany; field name optional (defaults to target name, plural for *ToMany);
`OneToMany ... to B{a}` also adds `a` ManyToOne on B. Options such as `paginate`, `dto`, `service` are ignored.
Errors are reported as `Line n: ...` (400).

## Generated files
- `backend/src/main/resources/db/migration/V1__create_generated_entities.sql` (SQL Server DDL, checks, FKs, join tables)
- `backend/src/main/java/<appforge.generator.base-package>.app<id>/` entity, repository, dto/request, dto/response, mapper,
  service + impl, controller, constants (enums)
- `frontend/src/app/generated/<entity>/` model, service, list + form standalone components (signals, reactive forms)
- `designer/pages/<entity>-list|form.page.json`, `designer/forms/<entity>.form.json` (Form.io style)

Limitations: ManyToMany is mapped in the JPA entity only (not in request/response DTOs); to-one relations are exchanged as `<name>Id`.

## Test
`.\mvnw test` (H2 in SQL Server mode, runs the real Flyway migrations).
