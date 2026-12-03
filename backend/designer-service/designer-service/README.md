# designer-service (port 8084)

Visual page designer (GrapesJS-like component trees) and form builder (Form.io-like schemas) for MDTL AppForge.
Layout copied from the reference `application-service`.

## Run
```powershell
$env:APPFORGE_DB_URL = "jdbc:sqlserver://172.29.57.35:1433;databaseName=<your_db>;encrypt=true;trustServerCertificate=true"
$env:APPFORGE_DB_USERNAME = "empro_trainee"
$env:APPFORGE_DB_PASSWORD = "<set yourself, never commit>"
.\mvnw spring-boot:run "-Dspring-boot.run.profiles=local"
```
Swagger UI: http://localhost:8084/swagger-ui.html

Without the `local` profile, set `APPFORGE_JWT_SECRET` (HS256, min 32 bytes, same as identity-service).
JWT claims: `sub` = user id, `username`, `tenant`, `roles` (mapped to `ROLE_<role>`).

Tables (prefix `designer_`, Flyway history `flyway_history_designer`): `designer_pages`, `designer_page_versions`, `designer_forms`, `designer_custom_components` (V2), `designer_sites` (V3; V3 also adds page columns `seo`, `page_type`, `collection_key`, `url_pattern`).

Optional application check: `appforge.services.application.validate-application=true` makes create calls
`GET {APPFORGE_APPLICATION_URL}/api/v1/applications/{id}` (default off).

## API (`X-Tenant-Id` header, default `default`)
| Method | Path | Notes |
|---|---|---|
| GET | /api/v1/pages?applicationId= | pages of an app, ordered by sortOrder |
| GET | /api/v1/pages/{id} | |
| POST | /api/v1/pages | 201, version 1; slug/route generated if empty |
| PUT | /api/v1/pages/{id} | every save = new version; null layout/styles/settings keep current |
| DELETE | /api/v1/pages/{id} | also deletes versions |
| GET | /api/v1/pages/{id}/versions?page=&size= | newest first, no JSON bodies |
| GET | /api/v1/pages/{id}/versions/{version} | full snapshot |
| POST | /api/v1/pages/{id}/versions/{version}/restore | restored as a new version |
| GET | /api/v1/pages/{id}/export | `{html, css}` |
| GET | /api/v1/forms?applicationId=&search=&page=&size=&sort=&direction= | paged |
| GET/PUT/DELETE | /api/v1/forms/{id} | |
| POST | /api/v1/forms | 201, schema validated |
| POST | /api/v1/forms/{id}/validate-submission | body `{"data":{...}}` -> `{valid, errors[{field,rule,message}]}` |
| GET | /api/v1/designer/components | widget palette with default props |
| GET | /api/v1/designer/form-components | allowed form component types |
| GET | /api/v1/designer/custom-components?search=&page=&size=&sort=&direction= | paged; search matches name or type |
| GET/PUT/DELETE | /api/v1/designer/custom-components/{id} | PUT body as POST |
| POST | /api/v1/designer/custom-components | 201; body `{name, type, definition}` (definition = JSON object or array) -> `{id, tenantId, name, type, definition, createdBy, createdAt, updatedAt}` |

### Page JSON
```json
{ "applicationId": 5, "name": "Home", "slug": "home", "routePath": "/home", "sortOrder": 0, "home": true,
  "layout": { "id": "root", "type": "container", "props": {}, "styles": {"padding": "8px"}, "events": {},
              "children": [ { "id": "h1", "type": "heading", "props": {"text": "Hi", "level": 1} } ] },
  "styles": "body { margin: 0 }", "settings": { "title": "Home" } }
```
PUT has the same fields minus `applicationId`, plus optional `comment` (stored on the version).
Only one page per application is `home`; setting it clears the others.

### Form JSON
```json
{ "applicationId": 5, "name": "Leave", "display": "FORM",
  "schema": { "components": [
    { "type": "textfield", "key": "name", "label": "Name",
      "validate": { "required": true, "minLength": 2, "maxLength": 50, "pattern": "[A-Za-z ]+", "customMessage": "..." } },
    { "type": "number", "key": "days", "validate": { "min": 1, "max": 30 } },
    { "type": "textarea", "key": "reason", "conditional": { "show": true, "when": "days", "eq": "30" } },
    { "type": "datagrid", "key": "items", "components": [ { "type": "textfield", "key": "sku" } ] },
    { "type": "columns", "columns": [ { "components": [ ... ] } ] } ] } }
```
`display`: `FORM` or `WIZARD`. Input components need a unique key (datagrid children are unique within the grid);
panel/tabs/columns/button keys are optional. Schema errors return 400 with `fieldErrors` such as
`"components[2].key": "duplicate key 'name'"`. `validate.custom` is browser-only (not evaluated on the server).

### Website (Phase W1)
| Method | Path | Notes |
|---|---|---|
| GET | /api/v1/designer/sites/by-app/{applicationId} | site settings; created with defaults when missing |
| PUT | /api/v1/designer/sites/by-app/{applicationId} | body `{siteName, theme, header, footer, menus, faviconUrl, logoUrl, seoDefaults, customDomain}`; null keeps, "" clears URL/domain fields; 400 `fieldErrors` on bad structure |
| GET | /api/v1/designer/themes | 7 presets `[{key, name, theme:{colors{primary,secondary,background,text,accent}, fonts{heading,body}, radius, spacing}}]` |
| GET | /api/v1/designer/sections | 10 templates `[{key, name, category, description, layout}]`: hero, features, testimonials, pricing, gallery, contact, team, faq, cta, footer |

Site response: `{id, tenantId, applicationId, siteName, theme, header, footer, menus, faviconUrl, logoUrl, seoDefaults, customDomain, publishedAt, createdBy, createdAt, updatedBy, updatedAt}`.
Menus: `[{id, label, items:[{label, pageSlug|url, children[]}]}]`; header/footer are node trees validated like page layouts.
Pages accept/return `seo {title, description, ogImage, canonical, noIndex}`, `pageType` (STATIC|DYNAMIC_ITEM|DYNAMIC_LIST, default STATIC),
`collectionKey` (required for dynamic pages) and `urlPattern` (e.g. `/blog/{slug}`).
New widget types: navbar, hero, gallery, video, map, socialLinks, spacer, icon, richText, collectionRepeater, loginButton, memberContainer.
`video`/`map` URLs must be http(s) (400 otherwise); the exporter renders them as sandboxed iframes, and richText is exported escaped.
Member tokens (`typ=member`) issued by runtime-service are rejected by this service.

## Test
`.\mvnw test` (H2 in SQL Server mode, runs the real Flyway migrations).
