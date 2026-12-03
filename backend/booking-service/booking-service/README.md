# booking-service (port 8092)

Wix Bookings-like appointments and classes for MDTL AppForge: services, staff, weekly hours, time off, availability and bookings.
Package `com.mdtl.appforge.booking`, tables `booking_*`, Flyway history table `flyway_history_booking`.

## Run
```
.\mvnw spring-boot:run "-Dspring-boot.run.profiles=local"   # security off
.\mvnw test                                                   # H2 in MSSQL mode
```
Environment variables: `APPFORGE_DB_URL`, `APPFORGE_DB_USERNAME`, `APPFORGE_DB_PASSWORD`, `APPFORGE_JWT_SECRET` (at least 32 bytes),
`APPFORGE_INTEGRATION_URL` (default http://localhost:8089), and optionally `APPFORGE_INTEGRATION_TOKEN` (a platform JWT for the reminder job).
To turn reminders on, set `appforge.booking.reminders.enabled=true`. The default is false. The job runs every 5 minutes (`interval-ms`).

## Security
- **Admin** (`/api/v1/booking/apps/{appId}/...`): needs a platform JWT plus the `X-Tenant-Id` header (default `default`). JWT `roles` become `ROLE_x`. Site member tokens get 401.
- **Public** (`/api/v1/public/apps/{appId}/...`): permitAll.
- **`my/bookings`**: needs `Authorization: Bearer <member token>`. The token is HS256, `typ=member`, `aud=site:{appId}`, and `sub` is the member id.
- **`POST bookings`**: the member token is optional. A valid one links the booking to the member. An invalid one returns 401.

Errors come back as `ApiError` `{timestamp,status,error,message,path,fieldErrors}`:
- 400 validation, bad timezone or time, range over 31 days
- 401 member token
- 404 not found
- 409 slot taken or duplicate slug
- 422 status transition, cancellation window, or staff not offering the service

All instants are UTC ISO-8601 (`2027-01-04T10:00:00Z`).

## Admin endpoints (base `/api/v1/booking/apps/{appId}`)
| Method | Path | Body / params | Response |
|---|---|---|---|
| GET | /services | | `ServiceResponse[]` |
| GET/PUT/DELETE | /services/{id} | PUT: ServiceRequest | ServiceResponse / 204 |
| POST | /services | ServiceRequest | 201 ServiceResponse + Location |
| GET | /staff | | `StaffResponse[]` |
| GET/PUT/DELETE | /staff/{id} | PUT: StaffRequest | StaffResponse / 204 |
| POST | /staff | StaffRequest | 201 StaffResponse + Location |
| GET | /staff/{id}/time-off | | `TimeOffResponse[]` |
| POST | /staff/{id}/time-off | `{from, to, reason}` | 201 TimeOffResponse |
| PUT/DELETE | /staff/{id}/time-off/{timeOffId} | PUT: same body | TimeOffResponse / 204 |
| GET | /bookings | `from,to` (instants, filter on start: from <= start < to), `staffId, serviceId, status, page=0, size=20 (max 500)` | `PageResponse<BookingResponse>` sorted by start |
| GET | /bookings/{id} | | BookingResponse |
| PATCH | /bookings/{id}/status | `{status}` | BookingResponse |
| PUT | /bookings/{id}/reschedule | `{start}` | BookingResponse (same staff; 409 if not free) |
| GET/PUT | /settings | SettingsRequest (null fields keep their value) | SettingsResponse |

Status machine:
- PENDING can go to CONFIRMED or CANCELLED.
- CONFIRMED can go to CANCELLED, COMPLETED or NO_SHOW.
- Any other change returns 422.

## Public endpoints (base `/api/v1/public/apps/{appId}`)
| Method | Path | Body / params | Response |
|---|---|---|---|
| GET | /services | | `PublicServiceResponse[]` (active only) |
| GET | /services/{slug} | | PublicServiceResponse |
| GET | /services/{slug}/availability | `from=YYYY-MM-DD&to=YYYY-MM-DD&staffId=` (at most 31 days) | `[{start,end,staffId,remaining}]` |
| POST | /bookings | CreateBookingRequest | 201 `{bookingId,reference,status,start,end}` |
| POST | /bookings/{reference}/cancel | `{email}` | `{bookingId,reference,status,start,end}` |
| GET | /my/bookings | member token; `page,size` | `PageResponse<BookingResponse>` |

## JSON shapes
```jsonc
// ServiceRequest (slug optional, derived from name; defaults: buffer 0, price 0, currency INR, capacity 1, active true, ONSITE)
{"name":"Consultation","slug":"consultation","description":"...","durationMinutes":60,"bufferMinutes":10,
 "price":500.00,"currency":"INR","capacity":1,"staffIds":[1,2],"active":true,"locationType":"ONSITE|ONLINE|CUSTOMER","location":"Room 1"}
// ServiceResponse = request fields + {"id","applicationId","createdAt","updatedAt"}
// PublicServiceResponse
{"id":3,"name":"Consultation","slug":"consultation","description":null,"durationMinutes":60,"price":500.00,"currency":"INR",
 "capacity":1,"locationType":"ONSITE","location":"Room 1","staff":[{"id":1,"name":"Alice"}]}
// StaffRequest (timezone defaults to the settings timezone); StaffResponse adds id, applicationId, createdAt, updatedAt
{"name":"Alice","email":"alice@example.com","timezone":"Asia/Kolkata","weeklyHours":{"MON":[{"from":"09:00","to":"17:00"}],"TUE":[...]}}
// TimeOffResponse
{"id":2,"staffId":1,"from":"2027-01-04T00:00:00Z","to":"2027-01-05T00:00:00Z","reason":"leave"}
// CreateBookingRequest
{"serviceSlug":"consultation","staffId":null,"start":"2027-01-04T10:00:00Z",
 "customer":{"name":"Asha","email":"asha@example.com","phone":"+91..."},"notes":"..."}
// BookingResponse
{"id":9,"applicationId":5,"reference":"BK-7K2M9QXH4TPA","serviceId":3,"serviceName":"Consultation","serviceSlug":"consultation",
 "staffId":1,"staffName":"Alice","status":"CONFIRMED","start":"...","end":"...",
 "customer":{"name":"Asha","email":"asha@example.com","phone":null},"notes":null,"memberId":null,
 "reminderSentAt":null,"cancelledAt":null,"createdAt":"...","updatedAt":null}
// SettingsResponse (defaults: UTC, 0, 60, true, 24, 24)
{"applicationId":5,"timezone":"UTC","minNoticeMinutes":0,"maxAdvanceDays":60,"autoConfirm":true,"cancellationHours":24,"reminderHoursBefore":24}
// PageResponse
{"content":[...],"page":0,"size":20,"totalElements":1,"totalPages":1}
```

## Availability rules (`availability/AvailabilityEngine`, pure, injectable `Clock`)
- **Days and windows:** each date is a calendar day in the staff member's IANA timezone. Weekly-hours windows become instants, and slots step by `durationMinutes` in real time, so DST days come out right. A window edge that falls in a DST gap moves forward.
- **Exclusions:** a slot is dropped if it overlaps time off. It is also dropped if `[start, end + serviceBuffer)` overlaps `[b.start, b.end + b.serviceBuffer)` of a PENDING or CONFIRMED booking of the same staff member.
- **Classes:** when capacity is above 1, bookings of the same service at the same start only use up capacity. `remaining` is capacity minus those bookings.
- **Notice and advance:** a slot must start at or after `now + minNoticeMinutes`. When `maxAdvanceDays > 0`, it must also start no later than `now + maxAdvanceDays`.

## Concurrency, references, reminders
- **Booking and reschedule:** both lock the staff row (`PESSIMISTIC_WRITE`) inside the transaction, then re-check the slot and write. So two concurrent requests cannot take the same slot; the loser gets 409.
- **Auto-assign:** tries the service's staff in ascending id order.
- **References:** `BK-` followed by 12 SecureRandom characters from a 32-character alphabet (60 bits). The value is unique (DB constraint).
- **Reminders:** CONFIRMED bookings that start within `reminderHoursBefore` (0 turns this off) are claimed by setting `reminder_sent_at` with a conditional UPDATE. Then `booking.reminder` is POSTed to integration-service `/api/v1/events` (`{applicationId, event, payload}`) on a best-effort basis. Each booking is reminded once, and a reschedule resets the reminder.
