# commerce-service (port 8091)

Online store for AppForge sites: products with variants, categories, coupons, carts, checkout and orders.
Package `com.mdtl.appforge.commerce`, tables `commerce_*`, Flyway history table `flyway_history_commerce`.

## Run / test
- `.\mvnw spring-boot:run "-Dspring-boot.run.profiles=local"` (security off; needs `APPFORGE_DB_URL/USERNAME/PASSWORD`)
- `.\mvnw test` (H2 in MSSQL mode)
- Env: `APPFORGE_JWT_SECRET` (platform + member tokens), `APPFORGE_COMMERCE_EVENTS_ENABLED` (default false),
  `APPFORGE_INTEGRATION_URL` (default http://localhost:8089)

## Security
- Admin `/api/v1/commerce/**`: platform JWT (HS256, `roles` -> `ROLE_x`), header `X-Tenant-Id` (default `default`).
  Site-member tokens (`typ=member` or `aud=site:*`) are rejected.
- Public `/api/v1/public/apps/{appId}/**`: permitAll. Carts need `X-Cart-Token`. `/my/orders` needs
  `Authorization: Bearer <member token>` (`typ=member`, `aud=site:{appId}`, numeric `sub`). Checkout accepts an
  optional member token to link the order to the member.
- Errors are `ApiError` JSON: `{timestamp,status,error,message,path,fieldErrors}`.
  400 validation, 401 bad/missing cart or member token, 404, 409 stock/duplicate/concurrent change, 422 business rule.

## Money
BigDecimal, HALF_UP, 2 decimals, always computed on the server. Currency is the store currency (default `INR`).
subtotal = sum(unitPrice x qty); discount = PERCENT of subtotal or FIXED, capped at subtotal;
tax = (subtotal - discount) x taxPercent / 100; shipping = 0 when the cart is empty or (subtotal - discount) >=
freeShippingOver, else shippingFee; total = subtotal - discount + tax + shipping.

## Admin endpoints (`/api/v1/commerce/apps/{appId}`)
| Method | Path | Body / query | Response |
|---|---|---|---|
| GET/PUT | `/settings` | `{currency, taxPercent, shippingFee, freeShippingOver?}` | Settings |
| GET | `/products` | `?status&search&categoryId&page&size` | PageResponse<Product> |
| GET/PUT/DELETE | `/products/{id}` | Product request | Product / 204 |
| POST | `/products` | Product request | 201 Product |
| GET/POST | `/categories` | `{name, slug?, parentId?}` | Category[] / 201 Category |
| GET/PUT/DELETE | `/categories/{id}` | | Category / 204 (422 if it has children) |
| GET/POST | `/coupons` | Coupon request | Coupon[] / 201 Coupon |
| GET/PUT/DELETE | `/coupons/{id}` | | Coupon / 204 |
| GET | `/orders` | `?status&search&from&to&page&size` (dates `yyyy-MM-dd`, UTC; search = number/email/name) | PageResponse<Order> |
| GET | `/orders/{id}` | | Order |
| PATCH | `/orders/{id}/status` | `{status}` | Order (422 invalid move) |

Order state machine: PENDING -> PAID -> FULFILLED -> DELIVERED; CANCELLED and REFUNDED from PENDING or PAID.
CANCELLED/REFUNDED return the stock. Every change is recorded in `history`. Moving to PAID raises `order.paid`.

## Public endpoints (`/api/v1/public/apps/{appId}`)
| Method | Path | Notes |
|---|---|---|
| GET | `/products?category&search&sort&page&size` | ACTIVE only; category = slug or id; sort = `newest` (default), `price_asc`, `price_desc`, `name_asc`, `name_desc` |
| GET | `/products/{slug}` | ACTIVE only |
| GET | `/categories` | Category[] |
| POST | `/carts` | 201 `{cartId, token}` (token shown once) |
| GET | `/carts/{cartId}` | `X-Cart-Token` |
| POST | `/carts/{cartId}/items` | `{productId, variantId?, quantity 1..999}`; merges same product/variant; variant required when the product has variants; 409 when short |
| PATCH | `/carts/{cartId}/items/{itemId}` | `{quantity}`; 0 removes |
| POST | `/carts/{cartId}/coupon` | `{code}`; blank removes; 422 with reason when invalid |
| POST | `/checkout` | `X-Cart-Token`, optional member bearer; 201 Checkout; 409 stock; 422 empty/checked-out cart or invalid coupon |
| GET | `/orders/{orderNumber}?email=` | 404 unless the email matches |
| GET | `/my/orders?page&size` | member token; PageResponse<Order> |

## JSON shapes
Product request:
```json
{"name":"Tee","slug":"tee","description":"...","images":["https://..."],"price":499.00,"compareAtPrice":599.00,
 "currency":"INR","sku":"TEE","trackInventory":true,"stock":10,"status":"DRAFT|ACTIVE|ARCHIVED","categoryIds":[1],
 "options":[{"name":"Size","values":["S","M"]}],
 "variants":[{"id":null,"sku":"TEE-S","optionValues":{"Size":"S"},"price":null,"stock":3}]}
```
Product response: request fields plus `id, applicationId, inStock, variants[{id,sku,optionValues,price,stock}],
createdAt, updatedAt, version`. Variant `price: null` means the product price. Variants are matched by `id` on PUT;
missing ones are deleted.

Category: `{id, name, slug, parentId}`.
Coupon: `{id, code, type:"PERCENT|FIXED", value, minOrder, startsAt, endsAt, usageLimit, usedCount, active, createdAt, updatedAt}`.
Settings: `{applicationId, currency, taxPercent, shippingFee, freeShippingOver, updatedAt}`.

Cart:
```json
{"cartId":3,"status":"OPEN","currency":"INR","itemCount":2,"couponCode":"SAVE10","couponMessage":null,
 "lines":[{"itemId":7,"productId":1,"variantId":null,"name":"Tee","slug":"tee","sku":"TEE","image":"https://...",
           "optionValues":{},"unitPrice":100.00,"quantity":2,"lineTotal":200.00,"available":true}],
 "subtotal":200.00,"discount":20.00,"tax":18.00,"shipping":50.00,"total":248.00}
```
`couponMessage` says why an applied coupon currently gives no discount.

Checkout request (unknown properties are rejected with 400, so card data can never be sent):
```json
{"cartId":3,"customer":{"name":"Asha","email":"asha@example.com","phone":"+91 98"},
 "shippingAddress":{"line1":"1 Main","line2":null,"city":"Chennai","state":"TN","postalCode":"600001","country":"IN"},
 "paymentMethod":"TEST"}
```
Checkout response: `{orderId, orderNumber:"ORD-000123", status:"PAID", total, currency, paymentReference:"TEST-..."}`.

Order:
```json
{"id":9,"applicationId":5,"orderNumber":"ORD-000009","status":"PAID","memberId":null,
 "customer":{"name","email","phone"},"shippingAddress":{"line1","line2","city","state","postalCode","country"},
 "lines":[{"id","productId","variantId","name","sku","image","optionValues","unitPrice","quantity","lineTotal"}],
 "history":[{"status":"PENDING","at":"...","note":"Order placed"},{"status":"PAID","at":"...","note":"Paid via TEST (...)"}],
 "currency":"INR","subtotal","discount","tax","shipping","total","couponCode","paymentMethod","paymentReference",
 "paidAt","createdAt","updatedAt"}
```
PageResponse: `{content[], page, size, totalElements, totalPages}`.

## Correctness notes
- Checkout runs in one transaction: re-price, check coupon (active, dates, usage limit, min order), decrement stock,
  increment coupon usage, create the order, pay. Products, variants, coupons and carts carry `@Version`, so concurrent
  checkouts of the last unit fail with 409 instead of overselling.
- Order numbers are `ORD-` + zero-padded order id: unique, and also enforced by a unique key on (app_id, order_number).
- Cart tokens: 32 random bytes; only the SHA-256 is stored and compared in constant time.
- Payments go through `PaymentProvider`; only `TestPaymentProvider` (method `TEST`) exists.
- `order.paid` is POSTed to integration-service `/api/v1/events` after commit, only when
  `appforge.commerce.events.enabled=true`; failures are logged and never fail the checkout.
