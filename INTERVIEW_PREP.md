# MyMart Microservices — Interview Preparation Guide

Everything below is grounded in the actual codebase. File paths are relative to `mymart-microservices/`.

---

## 1. END-TO-END SCENARIOS

### a) Registration → Login → JWT

**Register** — `POST /api/auth/register` → gateway (public path) → `user-service` `AuthService.register()`:
1. Validates email uniqueness, BCrypt-encodes password (`PasswordEncoder`).
2. Saves `User` entity to `mymart_user_db`.
3. Generates email-verification token (`EmailVerificationToken`, TTL hours) via `SlugUtil.randomToken()`.
4. Publishes Kafka events asynchronously (`@Async("eventPublisherExecutor")`):
   - `email-events` → `WELCOME` + `EMAIL_VERIFICATION` (consumed by `EmailEventConsumer` in notification-service → SMTP email)
   - `notification-events` → `CREATE_NOTIFICATION` (consumed by `NotificationEventConsumer` → in-app notification row)
5. Returns `AuthResponse` with access + refresh tokens.

**Login** — `POST /api/auth/login` → `AuthService.login()`: verifies BCrypt password, checks account status, issues JWT via `JwtService` (claims: `sub`=userId, `role`, `email`, `type`="access") + stores `RefreshToken` entity for rotation/revocation.

**JWT structure**: HMAC-SHA256 signed with `jwt.secret` (min 32 bytes enforced in `JwtAuthenticationGatewayFilter` constructor). Access token carries `type=access` claim — gateway rejects refresh tokens used as access tokens.

### b) Admin creates category → product with image

1. `POST /api/categories` (JWT, `hasRole('ADMIN')`) → `category-service` → MySQL `mymart_category_db`.
2. Image upload: `POST /api/uploads/images?directory=products` → routed to **product-service** `UploadController` (`@PreAuthorize("hasRole('ADMIN')")`) → `StorageService` (local disk or cloud) → returns URL. Directory whitelist: `products|categories|banners|misc`, regex-validated.
3. `POST /api/products` → `product-service` → validates category exists via `CategoryClient` (Feign → category-service `/internal/**`) → saves product + images to `mymart_product_db`.

### c) Cart → coupon → order

1. `POST /api/cart/items` → `cart-service` → validates product via `ProductClient` Feign → saves to `mymart_cart_db`.
2. `POST /api/orders` → `order-service` `OrderService.createOrder()` — **the core saga orchestration**:
   - `UserClient.getUser(userId)` + `UserClient.getAddress(addressId)` — Feign to user-service `/internal/**`
   - Aggregates quantities per product, `ProductClient.getProductsByIds()` → validates ACTIVE status + stock
   - **Prices computed server-side from DB** — client amounts never trusted
   - Coupon: `CartClient.validateCoupon(code, subtotal)` → `/internal/cart/coupons/validate`
   - Shipping/tax rules: free shipping ≥ threshold, flat fee below, tax % on (subtotal − discount)
   - **Stock reservation**: `ProductClient.decrementStock(productId, qty)` per item — atomic decrement in product-service; throws `InsufficientStockException` on failure
   - Saves `Order` (status `PAYMENT_PENDING`, paymentStatus `PENDING`) + `OrderItem`s + `OrderStatusHistory` to `mymart_order_db`
   - `InventoryClient.recordTransactions(...)` → inventory-service logs `RESERVATION` transactions (audit trail, not stock owner — product-service owns `stockQuantity`)
   - `CartClient.useCoupon(code)` + `CartClient.clearCart(userId)`
   - Kafka: `ORDER` notification + `ORDER_CONFIRMATION` + `ADMIN_NEW_ORDER` email events

### d) Payment → Razorpay → webhook → refund

1. `POST /api/payments` → `payment-service` `PaymentService.createPayment()`:
   - `OrderClient.getOrder(orderId)` — Feign fetch, ownership check (`order.userId == JWT userId`)
   - Rejects if already PAID or SUCCESS payment exists (idempotent)
   - **Reuses existing PENDING payment** for same order+gateway (idempotency key pattern)
   - `RazorpayPaymentGateway.createOrder()` → Razorpay Orders API (amount in paise) → returns `gatewayOrderId` + `keyId` for checkout.js
   - Saves `Payment` row (PENDING) in `mymart_payment_db`
2. Frontend completes Razorpay checkout → `POST /api/payments/verify` → `verifyPayment()`:
   - `Utils.verifyPaymentSignature()` HMAC check + **authoritative re-fetch** of payment status from Razorpay (`fetchPaymentStatus` must be `captured`/`authorized`)
   - On success: `OrderClient.markOrderPaid(orderId, method)` → order-service sets `paymentStatus=PAID`, transitions `PAYMENT_PENDING → CONFIRMED`, publishes notifications
   - On failure: `markOrderPaymentFailed` → order → `PAYMENT_FAILED`
3. **Webhook** `POST /api/webhooks/razorpay` (public path, no JWT):
   - `PaymentWebhookService.handleRazorpayWebhook()` — HMAC-SHA256 signature verify against webhook secret
   - **Idempotency**: `payment_webhook_events` table dedupes by `X-Razorpay-Event-Id` (or SHA-256 of payload)
   - Handles `payment.captured`, `payment.failed`, `order.paid`, `refund.created/processed/failed`
   - Status stored PROCESSING → PROCESSED/FAILED for retry/audit
4. **Refund**: `POST /api/payments/{id}/refund` → gateway refund API → `PaymentRefund` row → on full refund `OrderClient.markOrderRefunded()` → order `REFUNDED`; partial → `PARTIALLY_REFUNDED`. Webhook `refund.*` events reconcile async status.

### e) Inventory reservation → decrement

- Stock lives in **product-service** (`stockQuantity` column), not inventory-service.
- `POST /internal/products/{id}/stock/decrement` — atomic `UPDATE ... SET stock = stock - :qty WHERE stock >= :qty` style check; returns failure if insufficient.
- `inventory-service` is an **audit/ledger service**: `InventoryTransaction` rows (type RESERVATION/RELEASE/etc., orderId, productId, qty delta) via `/internal/inventory/transactions`.
- On order cancel: `OrderService.restoreInventory()` → `ProductClient.incrementStock` + release transactions.

### f) Order events → notifications

Kafka topics (all services share the same two topics — fan-out by `eventType`):

| Topic | Producers | Consumer | Payload discriminator |
|---|---|---|---|
| `email-events` | user, order, payment `*EventPublisher` | `EmailEventConsumer` (notification-svc) | `eventType`: WELCOME, EMAIL_VERIFICATION, PASSWORD_RESET, ORDER_CONFIRMATION, ORDER_CANCELLED, SHIPPING, DELIVERY, PAYMENT_CONFIRMATION, PAYMENT_FAILED, ADMIN_NEW_ORDER |
| `notification-events` | same | `NotificationEventConsumer` | `eventType=CREATE_NOTIFICATION` + type/title/message/referenceId |

Publishing is `@Async` + try/catch — **Kafka failure never breaks the business transaction** (fire-and-forget with logged error). Consumer group: `notification-service`. `ADMIN_NEW_ORDER` fans out to all admin users via `UserClient` Feign inside the consumer.

### g) Review → rating aggregation

1. `POST /api/products/{id}/reviews` → review-service `ReviewService.createReview()`:
   - Duplicate check (`existsByProductIdAndUserId`), `ProductClient.getProduct()` existence check
   - Saves review (auto-APPROVED), then `recalculateProductRating()`:
     - `reviewRepository.averageRating(productId)` + `countApproved(productId)` (DB aggregate query)
     - `ProductClient.updateRating(productId, {average, count})` → `PUT /internal/products/{id}/rating` on product-service
   - Listing resolves reviewer names via `UserClient.getUsersByIds()` (batch, one Feign call)
2. Note: reviews are **not verified-purchase** — any authenticated user can review once per product. (Gap — see §5.)

### h) Admin dashboard aggregation

`admin-service` has **no database** — pure aggregation/BFF:
- `AdminService.getDashboardStats()` fans out 3 parallel-ish Feign calls:
  - `OrderClient.getStats()` → `/internal/orders/stats`
  - `ProductClient.getStats()` → `/internal/products/stats`
  - `UserClient.countByRole("CUSTOMER")` → `/internal/users/count`
- `getRevenueChart`/`getOrdersChart` → order-service; `getCategoryDistribution` → product-service distribution + category-service `getCategoryMap()` for names.
- All clients have `fallbackFactory` — degraded dashboard returns partial/empty data instead of 500.

---

## 2. CONCEPT QUESTIONS (with code references)

### Service discovery & load balancing
- Eureka server on 8761; every service has `@EnableDiscoveryClient` + `eureka.client.service-url`.
- Gateway routes use `lb://<service-name>` (Spring Cloud LoadBalancer) — DNS-free, instance-list based LB. See `api-gateway/src/main/resources/application.yml` routes.
- Feign clients use `name = "order-service"` etc. — resolved via Eureka too.
- Health: `/actuator/health` with probes enabled; Eureka evicts after missed heartbeats.

### API Gateway filters, JWT, header propagation
- `JwtAuthenticationGatewayFilter` (`api-gateway/.../filter/`): `GlobalFilter`, `Order=-100` (runs early).
- Public paths from `app.gateway.public-paths` (AntPathMatcher): auth endpoints, product/category GETs, webhooks, actuator.
- On valid token: mutates request adding `X-User-Id` (sub), `X-User-Role`, `X-User-Email`.
- **Defense in depth**: each service ALSO runs `common-library`'s `JwtAuthenticationFilter` re-validating the JWT signature, plus `SecurityConfig` per service (`hasRole('ADMIN')` on `/api/admin/**`). `SecurityUtils.getCurrentUserId()` reads the authenticated principal.
- `/internal/**` has **no gateway route** — unreachable externally; `InternalAuthFilter` requires `X-Internal-Token` (constant-time `MessageDigest.isEqual` compare) attached automatically by `InternalTokenFeignInterceptor`.

### Feign vs REST vs Kafka — decision rule in this codebase
- **Feign (sync)**: when the caller needs the result to proceed — product validation, address lookup, stock decrement, coupon validation, order status callbacks, admin aggregation.
- **Kafka (async)**: side-effects that must not block/fail the main flow — emails, in-app notifications.
- **Direct REST**: none between services — everything is Feign or Kafka.
- Every Feign client has `fallbackFactory` + Resilience4j circuit breaker (`spring.cloud.openfeign.circuitbreaker.enabled=true`, instances configured per dependency in each service's `application.yml`: sliding-window 10, failure-rate 50%, 10s open, 3 half-open calls).

### Database-per-service
- 9 schemas: `mymart_user_db` … `mymart_review_db`; admin-service none.
- Each service owns its tables; cross-service data via Feign (`/internal/**` read APIs returning DTOs like `ProductSummary`, `OrderSummary`, `UserSummary`).
- Trade-offs to cite: no distributed joins (denormalization — order stores customerName/email/address snapshot), no cross-service FK, eventual consistency for aggregates (product rating pushed, not joined), per-service Flyway migrations (`db/migration/V*.sql`, `ddl-auto: validate` in prod).

### Saga / consistency (order + payment + inventory)
- Not a formal saga — a **orchestrated flow with compensating actions**:
  - Order created → stock decremented → if payment fails: order → `PAYMENT_FAILED`, customer can retry payment (stock stays reserved) or cancel → `restoreInventory()` increments stock back.
  - Payment success → `markOrderPaid` idempotent (`if PAID return`).
  - Webhook + verify endpoint both can mark paid — idempotency guards everywhere.
  - Weakness to mention honestly: if order-service is down when payment succeeds, `OrderClient` fallback returns error and webhook logs it — no retry queue for the Feign callback (eventual consistency gap; Kafka events are the async safety net for notifications only).

### Circuit breaker / resilience
- Resilience4j via `spring.cloud.openfeign.circuitbreaker.enabled=true` + `fallbackFactory` on every `@FeignClient`.
- Example: `OrderClientFallbackFactory` (payment-service) returns `ApiResponse.error("Order service unavailable")` — callers handle gracefully.
- Kafka producer: `acks=all`, retries, `max.block.ms=3000` — bounded blocking; publish wrapped in try/catch + `@Async`.

### Security
- JWT at edge + re-validation per service; refresh token rotation in user-service.
- Role model: `ROLE_ADMIN`, `ROLE_CUSTOMER` from token claim; method security `@PreAuthorize`.
- Internal trust: `X-Internal-Token` shared secret, constant-time comparison, blank = dev-open (warn logged).
- Webhook auth: HMAC signature, not JWT — correctly excluded from gateway auth.
- Prod profile: no default secrets — `JWT_SECRET`, `DB_PASSWORD`, `INTERNAL_SERVICE_TOKEN` mandatory or fail-fast.

### Kafka event-driven architecture
- String serializer, JSON-map payloads with `eventType` discriminator (schema-less — mention as trade-off vs Schema Registry/Avro).
- Key = userId → per-user ordering.
- Consumer group `notification-service`; manual JSON parsing via Jackson `JsonNode`.
- At-least-once delivery; consumers are idempotent-ish (notification creation isn't deduped — minor gap).

### Docker / compose
- Per-service `Dockerfile.<name>` (multi-stage Maven build → JRE runtime, `Dockerfile.service` template).
- `docker-compose.prod.yml`: MySQL, Zookeeper, Kafka, Eureka, Config Server, 10 services, gateway, Prometheus, Grafana — ~15 containers.
- `init-db.sql` creates schemas; Flyway migrates.
- `render.yaml` Blueprint: same services as Docker web services on Render free tier + external MySQL (TiDB).

### Config Server & profiles
- `config-server` on 8888, `spring.config.import: optional:configserver:...` in every service.
- `dev` (default): localhost DB creds, dev JWT secret, open internal endpoints.
- `prod`: env-var driven, `ddl-auto: validate`, actuator limited to health/info/prometheus.
- Secrets via env vars / `.env` — never in repo (`.env.example` template).

### Observability
- Actuator + Micrometer: `/actuator/prometheus` on every service; Prometheus scrapes; Grafana dashboards (`observability/`).
- Health probes enabled (`management.endpoint.health.probes.enabled`).
- Structured-ish logging per service; `@Slf4j` everywhere.
- **Gap**: no distributed tracing (no Micrometer Tracing/Sleuth/Zipkin) — mention as improvement.

---

## 3. INTERVIEW Q&A DRILL (30 questions)

### Easy
1. **How many services and what does each do?** — 10 business + registry/config/gateway. Cite ports 8081–8090.
2. **What is Eureka?** — Service registry; services register on startup, gateway/Feign discover via `lb://`.
3. **Why API Gateway?** — Single entry, JWT auth edge, CORS, routing, header injection.
4. **JWT vs session?** — Stateless JWT, HMAC-SHA256, `type=access` claim prevents refresh-token misuse.
5. **Why database-per-service?** — Loose coupling, independent scaling; trade-off: no joins → denormalized snapshots on Order.
6. **What is Feign?** — Declarative HTTP client; `@FeignClient(name="order-service")` resolves via Eureka.
7. **What are Kafka topics used?** — `email-events`, `notification-events`; producers in user/order/payment, single consumer group in notification-service.
8. **What is `common-library`?** — Shared `ApiResponse`, `PageResponse`, exceptions, `SecurityUtils`, `JwtAuthenticationFilter`, `InternalAuthFilter`, Feign interceptor.
9. **How are images stored?** — product-service `StorageService` via `UploadController`, whitelisted directories, `/uploads/**` routed publicly.
10. **Dev vs prod differences?** — Secrets mandatory, `ddl-auto: validate` + Flyway, internal token enforced, actuator restricted.

### Medium
11. **Walk through order placement.** — See §1c; emphasize server-side pricing, atomic stock decrement, idempotent coupon use, Kafka side-effects.
12. **How do you prevent overselling?** — Atomic decrement `WHERE stock >= qty` in product-service inside the order transaction flow; check-then-act gap exists across services (mention honestly).
13. **How does payment confirmation work? Two paths?** — Synchronous verify endpoint (signature + Razorpay status re-fetch) AND async webhook; both idempotent via payment status + `payment_webhook_events` dedup.
14. **What happens if Kafka is down during order placement?** — `@Async` publisher try/catch → order still succeeds, notification lost (logged). Trade-off: availability over guaranteed delivery.
15. **How does admin-service work with no DB?** — BFF/aggregation via Feign `/internal/**` endpoints on each service; fallbacks degrade gracefully.
16. **How is service-to-service auth done?** — `/internal/**` not routed by gateway + `X-Internal-Token` header injected by Feign interceptor + constant-time check.
17. **Circuit breaker config?** — Resilience4j instances per dependency: window 10, 50% failure threshold, 10s open, 3 half-open probes; `fallbackFactory` returns `ApiResponse.error`.
18. **How are reviews aggregated onto products?** — review-service computes avg/count via JPA aggregate, pushes via `PUT /internal/products/{id}/rating`.
19. **How do you handle webhook replay attacks?** — HMAC signature verify + event-id dedup table + PROCESSING/PROCESSED status.
20. **How does refund flow work?** — payment-service → Razorpay refund API → `PaymentRefund` row → full refund triggers `markOrderRefunded` Feign → order REFUNDED; webhook reconciles async.

### Hard
21. **How would you handle order-service down when payment succeeds?** — Honest answer: webhook logs error, Feign fallback returns error; payment row stays SUCCESS with order unconfirmed — needs reconciliation job or `payment.succeeded` Kafka event consumed by order-service (suggest as improvement).
22. **Distributed transaction across order+payment+inventory?** — No 2PC; choreography via status fields + idempotent callbacks + compensating cancel/restore. Could mention Saga pattern formalization as future work.
23. **How do you scale a service?** — Stateless services + Eureka + `lb://` → run N replicas; only stateful concern is MySQL per service and local disk uploads (gap: uploads not shared — mention S3 for prod).
24. **How do you version APIs?** — Currently `/api/...` unversioned — gap; suggest `/api/v1/` prefix at gateway.
25. **What happens on duplicate order submission?** — Client-side disable + server idempotency on payment (reuse PENDING payment); order itself has no idempotency key — gap to mention.
26. **How do you secure internal endpoints in dev vs prod?** — Blank token = open (dev), prod mandatory; gateway has no `/internal` route so external unreachable anyway.
27. **Kafka ordering guarantees?** — Key=userId → ordered per user; partition count matters; consumers in one group.
28. **How do you debug a failed inter-service call?** — Correlation: orderNumber/paymentNumber as business keys across logs; Feign fallback logs cause; `/actuator/prometheus` metrics; (no tracing — gap).
29. **What if product-service returns stale stock?** — Decrement is atomic at write time; the pre-check in order-service is advisory only — final authority is the atomic UPDATE.
30. **How would you add a new service?** — Copy module pattern: own DB + Flyway, `@EnableDiscoveryClient`, `@EnableFeignClients`, SecurityConfig from common-library, Dockerfile, compose + render.yaml entry, gateway route.

---

## 4. CHECKOUT ARCHITECTURE DIAGRAM

```
React UI                API Gateway :8080              Services (Eureka :8761)
   │  POST /api/orders      │                                │
   │───────────────────────►│ JWT filter (Order=-100)         │
   │  Bearer JWT            │  ├─ public? → pass              │
   │                        │  └─ validate → add              │
   │                        │     X-User-Id/Role/Email        │
   │                        │──── lb://order-service ────────►│ OrderService.createOrder()
   │                        │                                │  ├─ Feign→ user-svc   /internal/users (addr, profile)
   │                        │                                │  ├─ Feign→ product-svc /internal/products/by-ids
   │                        │                                │  ├─ Feign→ cart-svc   /internal/cart/coupons/validate
   │                        │                                │  ├─ Feign→ product-svc /internal/products/{id}/stock/decrement (atomic)
   │                        │                                │  ├─ DB: order + items + history  (mymart_order_db)
   │                        │                                │  ├─ Feign→ inventory-svc /internal/inventory/transactions
   │                        │                                │  ├─ Feign→ cart-svc   useCoupon + clearCart
   │                        │                                │  └─ Kafka ──► email-events / notification-events
   │◄───────────────────────│◄── OrderResponse (PAYMENT_PENDING)│
   │  POST /api/payments    │                                │
   │───────────────────────►│──── lb://payment-service ──────►│ PaymentService.createPayment()
   │                        │                                │  ├─ Feign→ order-svc /internal/orders/{id}
   │                        │                                │  ├─ Razorpay Orders API (paise)
   │                        │                                │  └─ DB: payment PENDING (mymart_payment_db)
   │◄── gatewayOrderId,keyId│                                │
   │  Razorpay Checkout.js  │                                │
   │  POST /api/payments/verify                          │
   │───────────────────────►│──── payment-service ──────────►│ verifyPayment(): HMAC + status re-fetch
   │                        │                                │  ├─ Feign→ order-svc /internal/orders/{id}/paid
   │                        │                                │  │     → order CONFIRMED, paymentStatus PAID
   │                        │                                │  └─ Kafka payment emails/notifications
   │
   │  (async, anytime)      │                                │
   │  Razorpay ──webhook───►│ /api/webhooks/razorpay          │ PaymentWebhookService:
   │                        │  (public, HMAC verified)        │  signature → dedup (payment_webhook_events)
   │                        │                                │  → payment SUCCESS → Feign markOrderPaid (idempotent)
```

### Failure points & handling

| Failure | Handling |
|---|---|
| product-svc down during order | Feign circuit breaker opens → fallback → order fails fast with error (no partial order) |
| Stock decrement fails mid-loop | `InsufficientStockException` → `@Transactional` rollback of order; **but earlier decrements already committed in product-svc** — compensation gap (mention!) |
| Kafka down | Async publisher catches → order/payment succeeds, notification lost |
| order-svc down at payment verify | `OrderClient` fallback → error returned; payment marked SUCCESS anyway? — verify flow marks payment first then calls order; webhook retries path exists |
| Duplicate webhook | `payment_webhook_events.eventId` unique → skipped |
| Duplicate payment verify | Existing SUCCESS check + PENDING reuse → idempotent |
| Gateway down | Single point of failure — all traffic stops (typical; could add 2nd gateway) |

---

## 5. GAP ANALYSIS — what to say & what to fix

**Already strong (mention confidently):**
- Resilience4j circuit breakers + Feign fallbacks everywhere
- Webhook idempotency + signature verification
- Server-side price computation (never trust client)
- Atomic stock decrement
- Internal endpoint isolation (no gateway route + token)
- Prod fail-fast secrets, Flyway validate mode
- Prometheus metrics on every service

**Gaps — know them, have a one-line fix ready:**

| Gap | Interview answer | Minimal fix |
|---|---|---|
| No distributed tracing | "We correlate via orderNumber/paymentNumber in logs; tracing is next" | Add Micrometer Tracing + Zipkin/Tempo |
| No API versioning | "Routes are `/api/...`; versioning would be gateway-level prefix" | Add `/api/v1/` rewrite filter |
| Partial stock decrement on multi-item failure | "Order tx rolls back but product-svc decrements are separate txns — needs compensation loop" | On order failure, call `incrementStock` for already-decremented items (saga compensation) |
| Payment→order callback not retried if order-svc down | "Webhook + verify are idempotent; a reconciliation job would close the gap" | Publish `payment.succeeded` to Kafka; order-service consumes & marks paid |
| Local disk uploads not shared across replicas | "Single-instance storage; S3 would be the prod answer" | `StorageService` S3 implementation behind interface |
| Reviews not purchase-verified | "Currently one review per user per product; purchase verification via order-service Feign is an enhancement" | `OrderClient.hasDeliveredOrder(userId, productId)` check |
| No order idempotency key | "Client disables button; server relies on payment idempotency" | Accept `Idempotency-Key` header, store in order table |
| Schema-less Kafka JSON | "Simple map payloads; Avro/Schema Registry for evolution" | Keep as-is, mention trade-off |
| Notification consumer not deduped | "At-least-once may duplicate notifications" | Store processed event IDs |
| Single gateway SPOF | "Horizontal replicas behind LB; gateway is stateless" | Deploy 2+ replicas |

---

## 6. 60-SECOND ARCHITECTURE PITCH (memorize this)

> "MyMart is a Spring Cloud microservices e-commerce platform: React frontend → Spring Cloud Gateway on 8080 which validates JWTs and injects identity headers → 10 domain services discovered via Eureka — user, category, product, cart, order, payment, inventory, notification, review, and a database-less admin aggregation service. Each service owns its MySQL schema with Flyway migrations. Synchronous needs use Feign with Resilience4j circuit breakers and fallback factories over `/internal/**` endpoints protected by a shared internal token. Asynchronous side-effects — emails and in-app notifications — go through Kafka topics consumed by notification-service. Payments integrate Razorpay with HMAC-verified webhooks, idempotent event processing, and signature-verified checkout confirmation. Everything runs in Docker Compose with Prometheus and Grafana for observability, deployable to Render via blueprint."
