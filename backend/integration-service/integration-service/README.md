# integration-service (port 8089)

Outgoing webhooks, incoming webhooks, email templates/sending and external API connectors for MDTL AppForge.
Same layout as the reference `application-service`. Tables are prefixed `integration_`, Flyway history table
`flyway_history_integration`.

## Run
```powershell
$env:APPFORGE_DB_URL = "jdbc:sqlserver://172.29.57.35:1433;databaseName=<your_db>;encrypt=true;trustServerCertificate=true"
$env:APPFORGE_DB_USERNAME = "<user>"
$env:APPFORGE_DB_PASSWORD = "<set yourself, never commit>"
.\mvnw spring-boot:run "-Dspring-boot.run.profiles=local"
```
Swagger UI: http://localhost:8089/swagger-ui.html

## Environment variables
| Variable | Purpose |
|---|---|
| APPFORGE_DB_URL / _USERNAME / _PASSWORD | database |
| APPFORGE_JWT_SECRET | HS256 secret (>= 32 bytes), required unless profile `local` |
| APPFORGE_ENCRYPTION_KEY | Base64 of 32 random bytes; AES-GCM key for webhook/connector secrets. Required outside `local` before secrets can be saved (`local` uses a random in-memory key) |
| APPFORGE_SMTP_HOST, _PORT (587), _USERNAME, _PASSWORD, _AUTH, _STARTTLS, _FROM | SMTP. Without a host, sends are stored as FAILED |
| APPFORGE_INTEGRATION_PUBLIC_URL | base used to build incoming hook URLs |
| APPFORGE_CORS_ORIGINS | CORS |

Generate a key: `[Convert]::ToBase64String((1..32 | % { Get-Random -Max 256 }) -as [byte[]])` (or `openssl rand -base64 32`).

## API (`X-Tenant-Id` header, default `default`; a JWT `tenant` claim takes precedence)
| Method | Path | Notes |
|---|---|---|
| GET/POST | /api/v1/webhooks?applicationId= | create returns the generated signing secret once |
| GET/PUT/DELETE | /api/v1/webhooks/{id} | |
| GET | /api/v1/webhooks/{id}/deliveries | one row per attempt |
| POST | /api/v1/events | `{applicationId, event, payload}` -> 202, async delivery |
| GET/POST | /api/v1/incoming-hooks | create returns `token` + `url` once (only SHA-256 stored) |
| PATCH | /api/v1/incoming-hooks/{id}?enabled= | |
| DELETE | /api/v1/incoming-hooks/{id} | |
| GET | /api/v1/incoming-hooks/{id}/events | stored payloads |
| POST | /api/v1/hooks/{token} | **public**, stores raw body (max 256 KB), 202 |
| GET/POST | /api/v1/email/templates | `{{var}}` placeholders |
| GET/PUT/DELETE | /api/v1/email/templates/{id} | |
| POST | /api/v1/email/send | `{templateId}` or `{subject, body}`, `to[]`, `variables` |
| GET | /api/v1/email/logs | |
| GET/POST | /api/v1/connectors | auth NONE / API_KEY / BEARER / BASIC |
| GET/PUT/DELETE | /api/v1/connectors/{id} | secret never returned |
| POST | /api/v1/connectors/{id}/call | `{method, path, query, body}` |

## Webhook delivery
POST with JSON envelope `{id, event, tenantId, applicationId, webhookId, occurredAt, payload}` and headers
`X-AppForge-Event`, `X-AppForge-Delivery`, `X-AppForge-Signature: sha256=<hex HMAC-SHA256(secret, raw body)>`.
Receivers should compare in constant time. Network errors, 5xx, 408, 429 are retried up to 3 attempts
(backoff 1s, 2s); other 4xx are not retried. Redirects are never followed.

## SSRF guard
Targets must be http/https without credentials. Unless `appforge.integration.allow-private-targets=true`
(true in `local`), loopback, private, link-local (incl. 169.254.169.254), CGNAT, unique-local IPv6, multicast
and `localhost`/`.local`/`.internal` are rejected, checking every resolved address, on save and before each call.

## Email
Variable values are HTML-escaped into the body; the subject has CR/LF removed. Every send is logged
(SENT/FAILED with reason); SMTP problems never fail the request.

## Test
`.\mvnw.cmd -q -B test` (H2 in SQL Server mode, real Flyway migrations, random encryption key, mocked HTTP).
