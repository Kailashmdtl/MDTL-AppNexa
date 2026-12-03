# Wix-style features: roadmap and contract

Decided by the project owner on 2026-12-02: AppForge adds Wix-style features in four phases, in this order.
Wix is a functional reference only. Never copy its code, branding or designs.
AppNexa features will be added when the owner provides the list; the GitHub repo was empty when checked.
Live database: SQL Server 172.29.57.35, database `MDTL_APPFORGE` (credentials come from env vars only).

## Phase W1: Website builder + CMS + site members (done 2026-12-02; tested, not yet run live)
Deviations from the contract:
- The CMS key column is `collection_key` (KEY is a reserved word in SQL Server).
- New members start ACTIVE; PENDING is reserved for email verification.
- The public site must be fetched with the member token for members-only content.
- Apps deployed before W1 must be redeployed to get site, collections and forms into their snapshot.
### Backend contract
**designer-service, V3 migration**
- `designer_sites` (one per application):
  - `id`, `tenant_id`, `application_id` (unique per tenant)
  - `site_name`, `theme` NVARCHAR(MAX) JSON `{colors{primary,secondary,background,text,accent}, fonts{heading,body}, radius, spacing}`
  - `header` JSON (node tree), `footer` JSON (node tree)
  - `menus` JSON `[{id,label,items:[{label,pageSlug|url,children[]}]}]`
  - `favicon_url`, `logo_url`
  - `seo_defaults` JSON `{titleTemplate, description, ogImage, robotsIndex}`
  - `custom_domain` NVARCHAR(255) NULL, `published_at`, audit columns, `row_version`
- `designer_pages` gets a V3 column `seo` JSON `{title, description, ogImage, canonical, noIndex}` and `page_type` (STATIC | DYNAMIC_ITEM | DYNAMIC_LIST, default STATIC).
- Pages also get `collection_key` and `url_pattern` columns (e.g. `/blog/{slug}`) for dynamic pages.
- Built-in **theme presets** at `GET /api/v1/designer/themes`: at least 6 presets.
- Built-in **section templates** at `GET /api/v1/designer/sections`: hero, features grid, testimonials, pricing, gallery, contact, team, FAQ, CTA, footer. Each is a ready layout node tree using the existing widget types.
- New site widgets in the catalog: navbar (menu ref), hero, gallery, video, map embed (URL), social links, spacer, icon, rich text, collection repeater (`collectionKey`, item template), login button, member-only container.
- Endpoints:
  - `GET`/`PUT /api/v1/designer/sites/by-app/{applicationId}`: creates the site with defaults when missing.
  - `GET /api/v1/designer/themes`
  - `GET /api/v1/designer/sections`
  - Page PUT/POST accept `seo`, `pageType`, `collectionKey` and `urlPattern`.

**runtime-service, V3 migration**
- `runtime_collections`: CMS schema per app. Columns: `app_id`, `key` (unique per app), `name`, `fields` JSON `[{key,label,type: TEXT|RICH_TEXT|NUMBER|BOOLEAN|DATE|IMAGE|URL|REFERENCE|TAGS, required, unique}]`, `permissions` JSON `{read: ANYONE|MEMBERS|ADMIN, write: ADMIN|MEMBERS|ANYONE}`, `slug_field`.
- Records stay in `runtime_records`; they are validated against the collection fields when a schema exists.
- `runtime_site_members`:
  - `id`, `tenant_id`, `app_id`, `email` (unique per app), `password_hash` (BCrypt)
  - `display_name`, `status` PENDING|ACTIVE|BLOCKED, `roles` JSON, `created_at`, `last_login_at`
- Site members are the visitors of a published site. They are separate from AppForge platform users.
- Member login issues a JWT signed with `APPFORGE_JWT_SECRET`. It carries `aud=site:<appId>`, `typ=member` and `sub=member id`, and expires after 7 days.
- Endpoints, staying under `/api/v1/runtime/...`:
  - Collections CRUD: `/apps/{appId}/cms/collections` and `/{key}`.
  - **Public, no platform auth:**
    - `GET /api/v1/public/sites/{slug}`: active deployment snapshot plus site settings, for the public site renderer.
    - `GET /api/v1/public/sites/{slug}/collections/{key}/items`: paged, `?filter=field:value&sort=`, honouring the read permission.
    - `GET /api/v1/public/sites/{slug}/collections/{key}/items/by-slug/{itemSlug}`: for dynamic pages.
    - `POST /api/v1/public/sites/{slug}/members/signup`, `/login`, `/me`. `/me` needs the member token.
    - `POST /api/v1/public/sites/{slug}/forms/{formKey}/submit`: anonymous form submissions, which run the rules.
  - **Admin:** `GET /apps/{appId}/members` (paged), `PATCH /apps/{appId}/members/{id}/status`.
- The deployment snapshot now includes the site settings and the CMS collection schemas.
- **Security:** `/api/v1/public/**` is permitAll. Rate-limit login and signup (simple in-memory bucket per IP). Member tokens are accepted only on public endpoints.

### Frontend
- **Builder "Site" section:** site settings (name, logo, favicon), Theme (presets + custom colours and fonts, live preview), Header/Footer editors (reuse the page designer), Menus editor, SEO (defaults + per page), Domain (custom domain field + instructions).
- **Page designer:**
  - A "Sections" tab that inserts section templates.
  - The new widgets.
  - Page type STATIC or DYNAMIC (choose a collection and URL pattern).
  - The repeater binds `{{ item.field }}`.
- **CMS:** collection schema editor plus an items grid (add/edit/delete, image URL fields).
- **Members:** list, block or activate, and a member-only page setting.
- **Public site renderer** at `/site/:slug` and `/site/:slug/*path`:
  - Theme as CSS variables, header/menus/footer, and the routing of static and dynamic pages.
  - SEO meta via the Angular `Meta`/`Title` services.
  - Server-side rendering for public pages (prerender off, render mode Server).
  - Member signup/login/logout, and member-only containers and pages.
- **Fix:** switching apps while staying on Forms/Designer must reload for the new appId (subscribe to paramMap, not the snapshot).

## Phase W2 contract (done 2026-12-02; tested, not yet run live)
Deviations, per the service READMEs:
- Commerce: `X-Cart-Token` is required on every cart call.
- Commerce: checkout rejects unknown fields.
- Commerce: a store exists only after its first admin call.
- Commerce: product currency must equal the store currency.
- Booking: the booking start must equal a slot start.
- Booking: reschedule keeps the same staff member.
- Blog: comments go through `POST /public/sites/{slug}/blog/posts/{postSlug}/comments`.
- Open: a service-to-service token for calls without a user (order.paid, booking reminders, public rule calls). Env `APPFORGE_INTEGRATION_TOKEN` is read by booking-service only.
Common to all W2 services:
- **Layout:** each new service copies application-service (layout, security, Flyway, H2 tests, README) and is registered in CLAUDE.md, `start-all.ps1`, `stop-all.ps1` and `frontend/src/app/core/config/api.config.ts`.
- **Admin endpoints:** under `/api/v1/...` with a platform JWT (local profile: security off) and the `X-Tenant-Id` header.
- **Public endpoints:** under `/api/v1/public/apps/{applicationId}/...` and permitAll.
- **Member-only public endpoints:** require a site member token. It is HS256 with `APPFORGE_JWT_SECRET` and must carry `typ=member`, `aud=site:{applicationId}` and `sub` = member id. Reject member tokens on admin endpoints.
- **Money:** `DECIMAL(19,2)` plus a `currency` ISO code (default `INR`). Never store or accept card numbers.
- **Payments:** go through a `PaymentProvider` interface. Only a `TEST` provider is implemented: it marks the order PAID and returns a fake reference.

### commerce-service (port 8091, package `com.mdtl.appforge.commerce`, tables `commerce_*`, Flyway table `flyway_history_commerce`)
- **Admin:**
  - **Products:**
    - `/api/v1/commerce/apps/{appId}/products` CRUD.
    - Fields: `name`, `slug` (unique per app), `description`, `images[]` (URLs), `price`, `compareAtPrice`, `currency`, `sku`, `trackInventory`, `stock`, `status` DRAFT|ACTIVE|ARCHIVED, `categoryIds[]`, `options` (e.g. `[{name:"Size",values:["S","M"]}]`).
    - Variants: `{id, sku, optionValues{}, price, stock}`.
  - **Categories:** `/api/v1/commerce/apps/{appId}/categories` CRUD (`name`, `slug`, `parentId`).
  - **Coupons:** `/api/v1/commerce/apps/{appId}/coupons` CRUD.
    - Fields: `code` (unique per app), `type` PERCENT|FIXED, `value`, `minOrder`, `startsAt`, `endsAt`, `usageLimit`, `usedCount`, `active`.
  - **Orders:**
    - `/api/v1/commerce/apps/{appId}/orders`: list with filters status/search/date, paged.
    - `GET /{id}`.
    - `PATCH /{id}/status`: PENDING → PAID → FULFILLED → DELIVERED; CANCELLED and REFUNDED are allowed from PENDING/PAID. Invalid moves return 422.
  - **Shipping and tax settings:** `/api/v1/commerce/apps/{appId}/settings` GET/PUT.
    - Fields: `currency`, `taxPercent`, flat `shippingFee`, `freeShippingOver`.
- **Public:**
  - `GET .../products`: ACTIVE only, with `category`, `search`, `sort`, `page`.
  - `GET .../products/{slug}`.
  - `GET .../categories`.
  - **Cart:** `POST .../carts` returns `{cartId, token}`. The cart token is a random opaque string; anonymous visitors may use carts.
    - `GET .../carts/{cartId}` needs the `X-Cart-Token` header.
    - `POST .../carts/{cartId}/items` with `{productId, variantId?, quantity}`.
    - `PATCH .../carts/{cartId}/items/{itemId}` with `{quantity}` (0 removes the item).
    - `POST .../carts/{cartId}/coupon` with `{code}`.
    - The cart response has lines plus `subtotal`, `discount`, `tax`, `shipping` and `total`. **Prices are always computed on the server.**
  - **Checkout:** `POST .../checkout` with `{cartId, customer{name,email,phone}, shippingAddress{line1,line2,city,state,postalCode,country}, paymentMethod:"TEST"}`.
    - Creates the order (number like `ORD-000123`), reserves stock, increments coupon usage and runs payment.
    - Returns `{orderId, orderNumber, status, total, paymentReference}`.
    - Fails with 409 when stock is insufficient.
  - **Orders:** `GET .../orders/{orderNumber}?email=` looks up an order. `GET .../my/orders` needs a member token.
  - On PAID, POST `{event:"order.paid"}` to integration-service `/api/v1/events`. This is best effort, behind a property flag, and must not fail checkout.

### booking-service (port 8092, package `com.mdtl.appforge.booking`, tables `booking_*`, Flyway table `flyway_history_booking`)
- **Admin:**
  - **Services:** `/api/v1/booking/apps/{appId}/services` CRUD.
    - Fields: `name`, `slug`, `description`, `durationMinutes`, `bufferMinutes`, `price`, `currency`, `capacity` (1 = appointment, >1 = class), `staffIds[]`, `active`, `locationType` ONSITE|ONLINE|CUSTOMER, `location`.
  - **Staff:** `/api/v1/booking/apps/{appId}/staff` CRUD.
    - Fields: `name`, `email`, `timezone` (IANA), and `weeklyHours` `{MON:[{from:"09:00",to:"17:00"}],...}`.
  - **Time off:** `/api/v1/booking/apps/{appId}/staff/{id}/time-off` CRUD (`from`, `to` as Instant, `reason`).
  - **Bookings:**
    - `/api/v1/booking/apps/{appId}/bookings`: list with filters date range/staff/service/status, paged.
    - `GET /{id}`.
    - `PATCH /{id}/status`: PENDING|CONFIRMED|CANCELLED|COMPLETED|NO_SHOW.
    - `PUT /{id}/reschedule` with `{start}`.
  - **Settings:** `/api/v1/booking/apps/{appId}/settings` GET/PUT.
    - Fields: `timezone`, `minNoticeMinutes`, `maxAdvanceDays`, `autoConfirm`, `cancellationHours`, `reminderHoursBefore`.
- **Public:**
  - `GET .../services`, `GET .../services/{slug}`.
  - `GET .../services/{slug}/availability?from=YYYY-MM-DD&to=YYYY-MM-DD&staffId=`.
    - Returns `[{start, end, staffId, remaining}]` in UTC ISO-8601.
    - Slots are computed from weekly hours in the staff timezone, minus time off, existing bookings (plus buffer) and capacity, while respecting notice and advance limits.
    - At most a 31-day range.
  - `POST .../bookings` with `{serviceSlug, staffId?, start, customer{name,email,phone}, notes}`.
    - The slot is re-checked atomically; the request returns 409 when the slot is taken.
    - Returns `{bookingId, reference, status, start, end}`.
    - With no staffId given, it auto-assigns the first free staff member.
  - **Cancel:** `POST .../bookings/{reference}/cancel` with `{email}`, allowed only inside the cancellation window.
  - **Member bookings:** `GET .../my/bookings` needs a member token.
  - **Reminders:** a scheduled job (every 5 min, behind a property flag) sends a reminder event `booking.reminder` to integration-service `/api/v1/events` once per booking.

### Blog (runtime-service V4 and frontend; no new service)
- The blog uses CMS collections. A "Create blog" action calls the runtime endpoint `POST /api/v1/runtime/apps/{appId}/blog/setup`. It is idempotent and creates:
  - `posts`, with fields title, slug, excerpt, coverImage (IMAGE), body (RICH_TEXT), category (REFERENCE categories), tags (TAGS), author, publishedAt (DATE) and status (TEXT); read ANYONE, write ADMIN.
  - `categories`, with fields name and slug.
  - `comments`, with fields postSlug, authorName, body and approved (BOOLEAN); read ANYONE, write MEMBERS.
- **Public reads** only show posts with status=published and comments with approved=true. This is a server-side filter in the blog read path.
- **RSS:** `GET /api/v1/public/sites/{slug}/blog/rss.xml` returns RSS 2.0 of the latest 20 published posts, with everything XML-escaped.
- **Comment moderation (admin):** `GET /api/v1/runtime/apps/{appId}/blog/comments?approved=false`, `PATCH .../blog/comments/{id}` with `{approved}`, and `DELETE`.

### Frontend W2
- **Builder sidebar group "BUSINESS APPS":** Store, Bookings, Blog.
- **Store admin:** products (images by URL, options and variants matrix, inventory), categories, coupons, orders (detail, status changes, timeline), settings.
- **Bookings admin:** services, staff with a weekly-hours editor, time off, a bookings calendar (week view plus list), settings.
- **Blog admin:** setup button, posts editor (rich text sanitized), categories, comment moderation queue.
- **New site widgets:** `productGrid` (category filter), `productDetail` (dynamic by slug), `cartButton`, `cartPage`/`checkout`, `bookingWidget` (service → date → slot → details → confirm), `myOrders`, `myBookings`, `blogList`, `blogPost` (with comment form for members). They are rendered on `/site/:slug` and need routes `/site/:slug/shop/:productSlug`, `/site/:slug/cart`, `/site/:slug/checkout`, `/site/:slug/book/:serviceSlug` and `/site/:slug/blog/:postSlug` (built in, no page needed).
- **Cart storage:** cartId and token in browser storage per site. Order and booking confirmation screens.

## Phase W2: Business apps (summary)
Online store (products, variants, inventory, cart, checkout, orders, coupons; payment-provider interface with a test provider), Bookings (services, staff, availability, calendar, appointments, reminders via integration-service), Blog (posts, categories, tags, comments, RSS). Likely new services: commerce-service (8091), booking-service (8092), and the blog on runtime CMS.

## Phase W3: Marketing + Analytics
Contacts/CRM (from members, forms and orders), segments, email campaigns via integration-service email (templates, schedule, open/click tracking), forms inbox, site visitor analytics (page views, sessions, referrers, devices; a privacy-friendly beacon endpoint), and dashboards in reporting-service.
