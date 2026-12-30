# MyMart Microservices

MyMart e-commerce platform — microservices architecture only. The former
monolith has been removed; all functionality is served by the services below.

## Architecture

```
React Frontend (existing, unchanged)
        │  http://localhost:8080/api  (API Gateway)
        ▼
   API Gateway (Spring Cloud Gateway, port 8080)
        │  lb://<service>  (Eureka discovery)
        ▼
   ┌────────────┬──────────────┬───────────────┬────────────────┐
   │ user-svc   │ product-svc  │ order-svc     │ payment-svc    │
   │ category-  │ cart-svc     │ inventory-svc │ notification-  │
   │ service    │ review-svc   │ admin-svc     │ service        │
   └────────────┴──────────────┴───────────────┴────────────────┘
        │
   Eureka Server (8761)  +  Config Server (8888)  +  Kafka (async events)
        │
   MySQL — database per service (mymart_*_db)
```

## Modules

| Module | Port | Responsibility |
|---|---|---|
| `common-library` | — | Shared `ApiResponse`, `PageResponse`, exceptions, `SecurityUtils`, `SlugUtil` |
| `service-registry` | 8761 | Eureka Server |
| `config-server` | 8888 | Centralized config (`config-repo/`) |
| `api-gateway` | 8080 | Routing, CORS, JWT validation, identity headers |
| `user-service` | 8081 | Auth, users, addresses, JWT issuance |
| `category-service` | 8082 | Category CRUD |
| `product-service` | 8083 | Products, search, image storage |
| `cart-service` | 8084 | Cart, wishlist, coupons |
| `order-service` | 8085 | Orders, status, tracking |
| `payment-service` | 8086 | Razorpay, webhooks, refunds |
| `inventory-service` | 8087 | Stock levels, reservation |
| `notification-service` | 8088 | Notifications, email (Kafka consumers) |
| `review-service` | 8089 | Product reviews, rating aggregation |
| `admin-service` | 8090 | Dashboard, user mgmt, reports (Feign aggregation, no DB) |

## API Gateway Routes

| Path | Service |
|---|---|
| `/api/auth/**`, `/api/addresses/**`, `/api/users/**` | user-service |
| `/api/categories/**` | category-service |
| `/api/products/*/reviews/**`, `/api/reviews/**` | review-service |
| `/api/products/**`, `/uploads/**` | product-service |
| `/api/cart/**`, `/api/wishlist/**` | cart-service |
| `/api/orders/**`, `/api/admin/orders/**` | order-service |
| `/api/payments/**`, `/api/webhooks/**`, `/api/admin/payments/**`, `/api/admin/payment-gateway/**` | payment-service |
| `/api/inventory/**` | inventory-service |
| `/api/notifications/**`, `/api/admin/email/**` | notification-service |
| `/api/admin/**`, `/api/reports/**` | admin-service |

The gateway validates JWTs on non-public paths and forwards `X-User-Id`,
`X-User-Role`, `X-User-Email` headers. Each service re-validates authorization.

## Prerequisites

- JDK 21+
- Maven 3.9+
- Docker + Docker Compose (for MySQL/Kafka/infra)

## Running (Phase 2 — infrastructure only)

```bash
# 1. Start infra (MySQL, Kafka, Eureka, Config Server)
docker compose up -d mysql kafka zookeeper eureka config-server

# 2. Or run infra locally with Maven
cd service-registry && mvn spring-boot:run     # terminal 1
cd config-server && mvn spring-boot:run       # terminal 2
cd api-gateway && mvn spring-boot:run         # terminal 3
```

Verify:
- Eureka dashboard: http://localhost:8761
- Config server: http://localhost:8888/actuator/health
- Gateway: http://localhost:8080/actuator/health

## Production Deployment

### 1. Configure secrets

```bash
cp .env.example .env
# Fill in ALL values — JWT_SECRET (64+ chars), DB_ROOT_PASSWORD,
# INTERNAL_SERVICE_TOKEN, ADMIN_INIT_PASSWORD, payment & SMTP credentials
```

### 2. Build & start the full stack

```bash
docker compose -f docker-compose.prod.yml --env-file .env up -d --build
```

This starts: MySQL, Zookeeper, Kafka, Eureka, Config Server, all 10 business
services, API Gateway, Prometheus and Grafana.

### 3. Verify

- API Gateway: http://localhost:8080/api/products
- Eureka dashboard: http://localhost:8761
- Prometheus: http://localhost:9090
- Grafana: http://localhost:3000 (admin / `$GRAFANA_ADMIN_PASSWORD`)

### Production profile behaviour (`SPRING_PROFILES_ACTIVE=prod`)

- **No default secrets** — `JWT_SECRET`, `DB_PASSWORD`, `INTERNAL_SERVICE_TOKEN`,
  payment & SMTP credentials are mandatory env vars; services fail fast if missing.
- **JPA `ddl-auto: validate`** — schema changes only via Flyway migrations.
- **`/internal/**` endpoints require `X-Internal-Token`** — Feign clients attach it
  automatically; direct access is rejected with 401.
- **Actuator exposure limited** to `health`, `info`, `prometheus`.
- **Prometheus metrics** at `/actuator/prometheus` on every service.

### Local development

Default profile keeps dev-friendly defaults (local MySQL password, dev JWT secret,
open `/internal/**`). Never expose dev mode publicly.

## Database Migration

Per-service schemas are created by `init-db.sql` and managed by Flyway
migrations bundled in each service (`db/migration/V*.sql`).

## Status

- [x] Parent multi-module project
- [x] common-library
- [x] service-registry (Eureka)
- [x] config-server
- [x] api-gateway (routes + JWT filter)
- [x] docker-compose + init-db.sql
- [x] user-service (auth, users, addresses, JWT, Kafka events) — port 8081
- [x] category-service (categories, tree, admin CRUD, Feign product count) — port 8082
- [x] product-service (products, search/filters, image upload, internal stock APIs,
      Feign category validation) — port 8083
- [x] cart-service (cart, wishlist, coupons, Feign product/user) — port 8084
- [x] order-service (orders, status machine, tracking, Kafka events, admin aggregates) — port 8085
- [x] payment-service (Razorpay, webhooks, refunds) — port 8086
- [x] inventory-service (stock levels, reservation) — port 8087
- [x] notification-service (in-app notifications, SMTP email via Kafka) — port 8088
- [x] review-service (reviews CRUD, rating aggregation via Feign) — port 8089
- [x] admin-service (dashboard stats/charts, customer mgmt via Feign, no DB) — port 8090
- [x] ai-service (Spring AI assistant: chat + tool calling, smart search, recommendations) — port 8088 (PORT env)

## AI Assistant (ai-service)

The floating **MyMart AI Assistant** widget in the frontend talks to
`POST /api/ai/chat` (authenticated). The service uses **Spring AI** with an
OpenAI-compatible provider (Groq free tier by default) and exposes controlled
**tools** that call existing services — the AI never touches the database
directly and never fabricates prices, stock or order status.

### Capabilities

- Natural-language product search with budget filters (`searchProducts`)
- Product details and side-by-side comparison (`getProductDetails`, `compareProducts`)
- Order status / order history for the logged-in customer (JWT forwarded to
  commerce-service public APIs — ownership enforced downstream)
- Shipping & return policy answers (`PolicyService`, grounded in storefront copy)
- Seller profile help (SELLER role) and admin dashboard stats (ADMIN role)
- Conversation memory per `conversationId` (in-memory, 20 messages)
- Rate limiting: 20 chat requests/minute per user (`AI_CHAT_RATE_LIMIT`)

### Request / response

```json
POST /api/ai/chat
{ "conversationId": "optional", "message": "Find me a laptop under 60000" }
```

```json
{ "success": true, "data": {
    "conversationId": "...",
    "message": "Here are the laptops matching your budget.",
    "products": [ { "id": 1, "name": "...", "price": 59999, "...": "..." } ],
    "aiPowered": true } }
```

`products` contains real catalog products surfaced by tools so the frontend can
render product cards inside the chat.

### Configuration

| Env var | Purpose |
| --- | --- |
| `GROQ_API_KEY` | Groq API key (required for chat) |
| `GROQ_MODEL` | Model, default `openai/gpt-oss-120b` |
| `GROQ_SPRING_AI_BASE_URL` | Default `https://api.groq.com/openai` (no `/v1`) |
| `GEMINI_API_KEY` | Optional fallback for smart search |
| `AI_CHAT_RATE_LIMIT` | Requests/minute per user, default 20 |

### Tests

`mvn test -pl ai-service` covers the rate limiter, tool authorization rules
(customer/seller/admin), product collection and chat fallback behaviour.
