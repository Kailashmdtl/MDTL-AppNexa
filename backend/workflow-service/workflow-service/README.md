# workflow-service (port 8086)

Business rules and approval workflows for MDTL AppForge. Package `com.mdtl.appforge.workflow`.
Tables: `workflow_rules`, `workflow_definitions`, `workflow_instances`, `workflow_instance_history`
(Flyway history table `flyway_history_workflow`).

## Run
```
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"   # security off
.\mvnw.cmd -q -B test                                            # H2, MSSQL mode
```
Env vars: `APPFORGE_DB_URL`, `APPFORGE_DB_USERNAME`, `APPFORGE_DB_PASSWORD`, `APPFORGE_JWT_SECRET`,
`APPFORGE_INTEGRATION_URL` (default http://localhost:8089), `APPFORGE_CORS_ORIGINS`.
Swagger: `/swagger-ui.html`. All endpoints take the `X-Tenant-Id` header (default `default`).

## Security
JWT HS256 (secret `APPFORGE_JWT_SECRET`), subject = user id, claim `roles` -> `ROLE_x`.
Role `ADMIN` can act on any approval step. When security is disabled, endpoints that need a caller accept
`?userId=&roles=A,B`; with a JWT those parameters are ignored.

## Endpoints
| Method | Path | Purpose |
|---|---|---|
| GET/POST | `/api/v1/rules` | list (applicationId, trigger, key, paged) / create |
| GET/PUT/DELETE | `/api/v1/rules/{id}` | read / update / delete |
| PATCH | `/api/v1/rules/{id}/enabled?enabled=` | enable / disable |
| POST | `/api/v1/rules/evaluate` | `{applicationId, trigger, key, data, execute?}` -> `{valid, errors[], updatedData, actionsToRun[], matchedRuleIds}` |
| POST | `/api/v1/rules/expressions/check` | `{expression, data}` -> `{valid, result, error}` |
| GET/POST | `/api/v1/workflows` | list / create definition (version 1) |
| GET/PUT/DELETE | `/api/v1/workflows/{id}` | read / update (version+1) / delete (only without instances) |
| PATCH | `/api/v1/workflows/{id}/active?active=` | activate / deactivate |
| POST | `/api/v1/workflow-instances` | start `{definitionId, recordRef, data}` |
| GET | `/api/v1/workflow-instances` | list (status, definitionId, recordRef) |
| GET | `/api/v1/workflow-instances/{id}` | instance with history |
| GET | `/api/v1/workflow-instances/tasks/my` | my pending tasks (by user id or role) |
| POST | `/api/v1/workflow-instances/{id}/approve` | `{comment?}` |
| POST | `/api/v1/workflow-instances/{id}/reject` | `{comment}` (required) |
| POST | `/api/v1/workflow-instances/{id}/cancel` | `{comment?}` – starter or ADMIN |

## Rules
Trigger: `ON_SUBMIT, ON_CREATE, ON_UPDATE, ON_DELETE, MANUAL, SCHEDULED`. Enabled rules matching
application + trigger + key run by `priority` ascending. A blank condition always fires.
Actions (JSON list):
- `SET_FIELD` `{field, value}` or `params.expression` (dotted fields create nested objects; later rules see the new value)
- `VALIDATE_FAIL` `{message, field?}` -> `valid=false`
- `SEND_EMAIL` `params {to (list or comma string), subject, body | templateId, variables}`, `CALL_WEBHOOK` `params {event?, ...}`, `START_WORKFLOW`
  `params {definitionId, recordRef | recordRefField}` – returned as `actionsToRun` (status PENDING). With
  `execute=true` and valid data they are dispatched (integration-service `POST /api/v1/email/send` with `{templateId, subject, body, to[], variables = data + params.variables}`;
  CALL_WEBHOOK -> `POST /api/v1/events` with `{applicationId, event (params.event, default "rule.<ruleId>"), payload {ruleId, ruleName, data, config = params}}`, which fans out to webhooks subscribed to that event or `*`; START_WORKFLOW -> a new workflow instance) and marked DISPATCHED / FAILED. Invalid data -> SKIPPED.

The evaluation context is the record data plus `user` = `{id, roles, role}` (unless data already has `user`).

## Expression syntax
Hand-written parser (`expression/ExpressionEvaluator`); no script engine, SpEL or reflection.
- Values: numbers `5`, `-2.5`; strings `'a'` / `"a"` (escapes `\' \" \\ \n \t`); `true`, `false`, `null`; lists `[1, 'a']`
- Field refs: `amount`, `user.role`, `items.0.sku` (map keys / list indexes only; missing -> null)
- Operators: `== != > >= < <=`, `&&`, `||`, `!`, parentheses, `x in [..]`, `a contains b`
- Functions: `isEmpty(x)`, `length(x)`, `lower(x)`, `upper(x)`
- Precedence: `||` < `&&` < `!` < comparison (so `!a == b` means `!(a == b)`)
- Numbers compare numerically (numeric strings are coerced); comparisons with null are false except `==`/`!=`;
  `&&`/`||` short-circuit on truthiness (null, false, 0, "" and empty lists are false).
- Limits: 2000 chars, 500 tokens, nesting depth 32. Anything else (method calls, `T(..)`, `#{}`, `${}`, `;`, `=`) is rejected.

## Workflows
Step: `{name, approverRole | approverUserId, condition?, onApprove?, onReject?}`.
`onApprove` = next step name or `END` (default: next step in list, END after the last).
`onReject` = step to send back to, or empty/`END` -> REJECTED. Steps whose condition is false are skipped
(history `SKIPPED`). Instances keep a snapshot of the steps they started with.
Status: `RUNNING -> APPROVED | REJECTED | CANCELLED`. History: who, when, decision, comment.
