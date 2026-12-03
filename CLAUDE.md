# MDTL AppForge

## What this repository is
MDTL AppForge is an open-source No-Code / Low-Code application development platform (Motherson MDTL R&D).
Users visually design screens (drag & drop, like GrapesJS), build forms with validations (like Form.io),
bind widgets to datasources and queries (like Appsmith), generate entity CRUD backends (like JHipster),
preview and publish apps. These four projects are *functional references only* — never copy their code.

Main tasks for Claude:
1. Build or extend a backend microservice in the standard layout (see "Service layout").
2. Build or extend the Angular frontend (designer, form builder, runtime, admin).
3. Add a database change (always a new Flyway migration, never edit an applied one).

## Stack (source of truth = the files, not this list)
| Fact | Source of truth |
|---|---|
| Backend versions | each service `pom.xml` (Spring Boot 4.2, Java 17) |
| Frontend versions | `frontend/package.json` (Angular 22, standalone components, signals) |
| Database | SQL Server on the R&D server; schema = Flyway files in `src/main/resources/db/migration` |
| Requirements | `docs/REQUIREMENTS.md` |
| Brain answers / decisions | `BRAIN-ANSWERS.md`, `docs/decisions.md` |
| Reference service | `backend/application-service/application-service` |

## Services (each one under `backend/<name>/<name>/`)
| Service | Port | Responsibility |
|---|---|---|
| gateway-service | 8080 | API gateway: the only backend address the frontend calls (`/<service>/api/v1/...`), checks the token, sets the tenant |
| identity-service | 8081 | users, roles, login, JWT issue |
| tenant-service | 8082 | tenants / workspaces / org settings |
| application-service | 8083 | applications (metadata, status, versions) |
| designer-service | 8084 | pages, widget trees, layouts (GrapesJS-like JSON) |
| datasource-service | 8085 | DB / REST datasources, queries (Appsmith-like) |
| workflow-service | 8086 | business rules, triggers, approval flows |
| runtime-service | 8087 | serves published apps, executes queries |
| template-service | 8088 | app/page templates, entity (JHipster-like) generator |
| integration-service | 8089 | webhooks, email, external APIs |
| reporting-service | 8090 | reports, dashboards, exports |
| commerce-service | 8091 | online store: products, carts, checkout, orders, coupons (Wix Stores-like) |
| booking-service | 8092 | services, staff availability, appointments (Wix Bookings-like) |

Roadmap for Wix-style features: `docs/WIX-ROADMAP.md` (contracts per phase).

## Service layout (mandatory for every service)
Copy `application-service`. Package `com.mdtl.appforge.<service>` with:
`config/ (SecurityConfig, WebConfig, SwaggerConfig)`, `controller/`, `dto/request`, `dto/response`, `entity/`,
`repository/`, `service/` + `service/impl/`, `client/` (RestClient calls to other services), `mapper/`,
`exception/` (GlobalExceptionHandler), `validation/`, `security/`, `constants/`.
Resources: `application.yml`, `application-local.yml`, `db/migration/V<n>__<desc>.sql`.
Tests: `controller/`, `service/`, `repository/` under `src/test/java`.

## Rules that never change
- Never write a password, key or token into any file. DB credentials come from env vars
  `APPFORGE_DB_URL`, `APPFORGE_DB_USERNAME`, `APPFORGE_DB_PASSWORD`; JWT secret from `APPFORGE_JWT_SECRET`.
- Never edit an applied Flyway migration; add a new `V<n+1>__...sql`.
- Each service owns its own tables (prefix `af_<service>_` is not required, but no cross-service joins).
  Services talk over REST via `client/` classes only.
- Controllers never return entities — always DTOs via a mapper.
- All errors go through `GlobalExceptionHandler` and return `ApiError` JSON.
- A change is not done until it compiles (`mvnw -q verify`) and has a test.
- If a requirement is unclear, check `docs/REQUIREMENTS.md`; if still unclear, ask — do not invent.

## Build / run
- Backend: `cd backend/<svc>/<svc>; .\mvnw spring-boot:run "-Dspring-boot.run.profiles=local"`
- Tests: `.\mvnw test` (uses H2 in-memory, no server needed)
- Frontend: `cd frontend; npm start`
