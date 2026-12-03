# AppForge UI redesign: design + API contract

Source design: `docs/design/appforge-prototype.html` (a static prototype that keeps all data in the browser).
The real app must look and flow like it, but every action must call the real backend services.
Ignore the prototype's `/_sdk/*` scripts and `__codeletBootstrap__`; they belong to the tool that produced it.

## Look and feel (copy exactly)
- Fonts: DM Sans (body, 14px) and Manrope (headings), loaded from Google Fonts. Icons: lucide (use the `lucide-angular` npm package).
- Tokens: `--navy:#101a33 --blue:#456cf3 --ink:#17243c --muted:#748099 --line:#e5eaf2 --bg:#f5f7fb --green:#15866c`.
  Copy the full CSS from the prototype into `styles.scss`: card, btn (primary, danger, small), tag, notice, success, code, table, tool, canvas, modal, toast and the step bar.
- Shell:
  - **Sidebar:** navy, 242px wide, brand mark "A" with "MDTL AppForge / Build. Configure. Generate.".
    - "WORKSPACE" group: Dashboard, Applications.
    - "APPLICATION BUILDER" group: Overview, Data Models, Forms, Components, Workflows, Rules, Integrations, APIs, Preview, Versions, Publish, Settings.
    - Admin extras (Users, Tenants, Datasources, Queries, Reports, Dashboards, Approvals, Audit) go under a third "ADMINISTRATION" group.
  - **Top bar:** breadcrumb "Workspace / Page", plus a pill showing the environment and an avatar with initials.
  - **Page head:** eyebrow, h1, subtitle, and actions on the right.
  - **9-step bar** on the builder pages: Define Requirements → Create Application → Design Data Model → Build Forms → Configure Workflows → Generate APIs → Add Rules → Preview & Test → Publish & Integrate.
- The app-builder pages work on the **active application**, chosen with Open on an app card. It is kept in the URL `/apps/:appId/<page>` and in a signal. With no app selected, show the prototype's "Your canvas is ready" empty state.
- Login is real: identity-service, tenant `default`. The prototype's entry card becomes the login card, with the same look.
- Responsive breakpoints at 1150px and 720px, as in the prototype.

## Page → backend mapping
| Page | Backend |
|---|---|
| Dashboard | application list (counts), deployments count, template gallery (template-service, category APP) |
| Applications | application-service list, search, status/folder filters, duplicate, archive/restore, delete, import JSON (see Import) |
| Create wizard (3 steps) | POST application with the new fields below; template start = template-service instantiate, then create designer form/page from it |
| Overview | application detail + requirements (PUT), build checklist linking to the steps |
| Data Models | template-service entity models (fields, relations), SQL preview = generator preview (the `.sql` file), JSON schema view, import JSON / JDL |
| Forms | the existing form builder (`features/form-builder`), restyled to the prototype's 3-column designer |
| Components | built-ins = designer `/designer/form-components` and `/designer/components`; reusable = designer **custom-components** (new) |
| Workflows | workflow-service definitions (steps editor), run test = start instance on a test record + show history |
| Rules | workflow-service rules + "Test" = `POST /rules/evaluate` with sample data |
| Integrations | integration-service webhooks, connectors, incoming hooks, email |
| APIs | generator preview per entity (Java files) + endpoint list; Test console makes REAL calls to runtime records `/runtime/apps/{appId}/collections/{entityName}/records` |
| Preview | form renderer from the saved form; submit = POST runtime records `?trigger=ON_SUBMIT`; submission inbox = list records; checks = real health/config checks |
| Versions | runtime deployments = release snapshots (inspect, rollback, compare in the frontend), comments + collaborators (new), audit log (reporting `/audit?entityType=APPLICATION&entityId=`) |
| Publish | checklist (form saved, entities exist, workflow exists), application publish + runtime deployment with name/environment/notes (new), link to `/run/:slug` |
| Settings | tenant/workspace info, application branding (brand, themeColor) |

## New backend contract (backend agent implements, frontend agent consumes)
### application-service
- **V3 migration:** add to `applications`:
  - `category NVARCHAR(50) DEFAULT 'Custom' NOT NULL`
  - `target_users NVARCHAR(200) NULL`
  - `environment NVARCHAR(20) DEFAULT 'DEVELOPMENT' NOT NULL` (one of DEVELOPMENT, TEST, PRODUCTION)
  - `folder NVARCHAR(100) DEFAULT 'My applications' NOT NULL`
  - `brand NVARCHAR(150) NULL`
  - `requirements NVARCHAR(MAX) NULL`
  - `template NVARCHAR(100) NULL`
- **Request/response DTOs:** the create and update requests and `ApplicationResponse` gain `category, targetUsers, environment, folder, brand, requirements, template`, all optional on requests with the defaults above.
- `GET /api/v1/applications`: adds an optional `folder` filter.
- `POST /api/v1/applications/{id}/duplicate` returns 201 with a new DRAFT copy named "<name> Copy" and a unique slug.
- `PATCH /api/v1/applications/{id}/requirements` takes `{requirements}`.
- **V4 migration:**
  - `application_comments (id, tenant_id, application_id, author_id, author_name, text NVARCHAR(2000), created_at)`
    - `GET`/`POST /api/v1/applications/{id}/comments` (POST body `{text}`), `DELETE /api/v1/applications/{id}/comments/{commentId}` (author or ADMIN only).
  - `application_collaborators (id, tenant_id, application_id, user_id, display_name, role EDITOR|VIEWER|OWNER, created_at, unique app+user)`
    - `GET`/`POST /api/v1/applications/{id}/collaborators` (POST body `{userId, displayName, role}`), `DELETE /api/v1/applications/{id}/collaborators/{collabId}`.
### designer-service
- **V2 migration:** `designer_custom_components (id, tenant_id, name, type, definition NVARCHAR(MAX) JSON, created_by, created_at, updated_at, row_version)`.
- CRUD at `/api/v1/designer/custom-components`: list (paged, search), get, create `{name, type, definition}`, update, delete.
### runtime-service
- **V2 migration:** deployments gain `name NVARCHAR(150) NULL`, `environment NVARCHAR(20) DEFAULT 'DEVELOPMENT' NOT NULL` and `notes NVARCHAR(2000) NULL`.
- `POST /deployments` accepts an optional body `{name, environment, notes}`; responses include them.

### Import / export of applications (frontend only)
- **Export:** collect the app, its pages, forms, entity models, rules and workflows into one JSON file.
- **Import:** create the app, then each part, through the existing endpoints.
