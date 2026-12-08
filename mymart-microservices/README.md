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
