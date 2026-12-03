# Decisions

## DEC-1 Inter-service calls use Spring RestClient, not OpenFeign
Status: active
Context: Spring Boot 4.2 is newer than stable Spring Cloud releases.
Decision: `client/*Client.java` classes use `RestClient` with base URL from `appforge.services.<name>.url`.

## DEC-2 Credentials only from environment variables
Status: active
Decision: `APPFORGE_DB_URL`, `APPFORGE_DB_USERNAME`, `APPFORGE_DB_PASSWORD`, `APPFORGE_JWT_SECRET`.

## DEC-3 Tests run on H2 (MSSQL mode), not the R&D server
Status: active
Decision: `src/test/resources/application.yml` uses H2; Flyway SQL must be valid for SQL Server and H2 MSSQL mode.

## DEC-4 Security: stateless JWT (HS256) validated in every service; disabled in `local` profile via `appforge.security.enabled=false`
Status: active

## DEC-5 One API gateway (Spring Cloud Gateway), no Eureka
Status: active
Context: Spring Cloud 2026.0 supports Spring Boot 4.2. Services run on fixed ports, so discovery adds nothing yet.
Decision: the frontend calls only gateway-service (8080). It verifies the JWT and replaces `X-Tenant-Id` with the
tenant of the token, because the services trust that header. Outside local development, block ports 8081-8092 from users.

## DEC-6 Public sign-up creates a new organization
Status: active
Decision: `POST /api/v1/auth/signup` always creates a new tenant with the caller as ADMIN; it never joins an existing one.
Turn it off with `APPFORGE_SIGNUP_ENABLED=false`.
