# MDTL AppForge – Requirements

Status legend: [ ] not started, [~] in progress, [x] done.

## 1. Objective
Enterprise No-Code / Low-Code platform. Non-technical users build apps visually; developers can customise
generated code. References (functional only): Appsmith, Form.io, GrapesJS, JHipster.

## 2. Feature map (by reference)
### From GrapesJS – visual designer (designer-service + frontend/designer)
- [ ] Drag & drop canvas, block/component palette, layer tree, nested containers
- [ ] Style manager (spacing, colours, typography), responsive device preview (desktop/tablet/mobile)
- [ ] Trait/property panel per component, undo/redo, copy/paste, keyboard shortcuts
- [~] Page JSON storage + versioning, export HTML/CSS (designer-service); asset manager (images) open

### From Form.io – form builder (designer-service + frontend/form-builder)
- [ ] Form components: text, number, email, password, textarea, select, radio, checkbox, date, file, datagrid, panel, tabs, columns
- [ ] Validations: required, min/max, length, regex, custom expression; conditional show/hide; calculated values
- [~] Form JSON schema + server-side submission validation (designer-service); renderer, stored submissions, wizard UI open

### From Appsmith – data & logic (datasource-service, runtime-service, workflow-service)
- [~] Datasources: SQL Server, PostgreSQL, MySQL, REST API (datasource-service)
- [ ] Queries with parameters bound to widget values (`{{ input1.value }}`), run on page load / on event
- [ ] Widgets: table, chart, form, button, input, modal, tabs, list; events -> actions (run query, navigate, show alert)
- [ ] App/page navigation, role-based access per app, git-like versions, publish / unpublish

### From JHipster – generation (template-service)
- [x] Entity designer (fields, types, relations 1-1 / 1-n / n-n), JDL-like import
- [x] Generate DB table (migration), CRUD REST API and CRUD screens from entity
- [x] Export generated Spring Boot + Angular project as zip (Low-Code path)

### Platform
- [~] Application management (application-service) – create, list, update, status DRAFT/PUBLISHED/ARCHIVED
- [~] Business rules + approval workflows (workflow-service) – rules with safe expressions, /rules/evaluate, multi-step approvals, my tasks
- [ ] Identity: login, JWT, roles (ADMIN, DEVELOPER, DESIGNER, VIEWER)
- [ ] Multi-tenant workspaces
- [ ] Reports / dashboards, audit log, Swagger for every service, Docker compose

## 3. Technology
Angular 22 + TypeScript, Spring Boot 4.2 / Java 17 microservices, SQL Server (R&D server), Flyway, JWT.

## 4. Environment
R&D SQL Server: 172.29.57.35 (also given as 172.29.55.35 — confirm which one is correct).
User: empro_trainee. Password: set by the developer in env var `APPFORGE_DB_PASSWORD` (never committed).
