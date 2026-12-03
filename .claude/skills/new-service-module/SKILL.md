---
name: new-service-module
description: Use when asked to build, implement or add an entity/feature to an MDTL AppForge backend microservice (e.g. "build tenant-service", "add pages to designer-service").
---

# Build a backend feature in the standard layout

## Steps
1. Read `CLAUDE.md` and the matching section of `docs/REQUIREMENTS.md`.
2. Open the reference: `backend/application-service/application-service` — copy its structure, naming and style.
3. Add a Flyway migration `V<next>__<desc>.sql` (SQL Server + H2 MSSQL compatible).
4. Entity -> Repository -> request/response DTOs -> Mapper -> Service + Impl -> Controller.
5. Exceptions via `GlobalExceptionHandler`; validations via `jakarta.validation` + `validation/` package.
6. Tests: service (Mockito), controller (MockMvc standalone), repository (@DataJpaTest on H2).
7. Run `.\mvnw -q test`. Fix until green.
8. Tick the item in `docs/REQUIREMENTS.md`.

## Never
- Hard-code credentials. Edit an applied migration. Return entities from controllers. Join another service's tables.
