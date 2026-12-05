# MyMart Backend

Production-oriented Spring Boot 3.x backend for the MyMart e-commerce application. Modular monolith architecture with JWT authentication, MySQL 8 + Flyway migrations, and integrations for AWS (S3/SES/SNS), Razorpay, and Stripe.

## Tech Stack

- **Java 21**, **Spring Boot 3.5.x**
- **MySQL 8.0** with **Flyway** migrations (no Hibernate auto-DDL)
- **Spring Security** + **JWT** (access + rotating refresh tokens) + BCrypt
- **Spring Data JPA**, Bean Validation
- **Swagger/OpenAPI 3** (`/swagger-ui.html`)
- **Apache POI** for Excel reports
- **AWS SDK v2** (S3 storage, SES/SNS email/notifications)
- **Razorpay** and **Stripe** payment gateways (sandbox mode by default)

## Project Structure

```
com.mymart
├── admin/          # Dashboard stats, charts, customer management
├── auth/           # Registration, login, JWT, refresh tokens, password reset
├── address/        # Customer delivery addresses
├── category/       # Product categories (hierarchical)
├── product/        # Product catalog, search, filters, images
├── cart/           # Shopping cart + coupons
├── order/          # Orders, status lifecycle, inventory transactions
├── payment/        # Payment gateways (sandbox/razorpay/stripe), refunds, webhooks
├── notification/   # In-app notifications + preferences + email
├── report/         # Excel/JSON business reports
├── user/           # User entity, admin user management
├── common/         # ApiResponse, PageResponse, exceptions, constants, utils
├── config/         # Security, CORS, Swagger, AWS, async, admin initializer
└── storage/        # StorageService abstraction (local/S3)
```

## Prerequisites

- Java 21
- Maven 3.9+ (or use `./mvnw`)
- MySQL 8.0 (or Docker)

## Quick Start (Docker)

```bash
# Copy and edit environment variables
cp .env.example .env   # create your own .env with secrets

docker compose up --build
```

Backend: `http://localhost:8080` · API: `http://localhost:8080/api` · Swagger: `http://localhost:8080/swagger-ui.html`

## Local Development

1. Create MySQL database:
   ```sql
   CREATE DATABASE mymart_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   CREATE USER 'mymart_user'@'%' IDENTIFIED BY 'your_password';
   GRANT ALL PRIVILEGES ON mymart_db.* TO 'mymart_user'@'%';
   ```

2. Set environment variables (or use `application-dev.yml` defaults):
   ```bash
   export SPRING_DATASOURCE_URL=jdbc:mysql://localhost:3306/mymart_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
   export SPRING_DATASOURCE_USERNAME=mymart_user
   export SPRING_DATASOURCE_PASSWORD=your_password
   export JWT_SECRET=your-very-long-random-secret-at-least-32-bytes
   export ADMIN_INIT_PASSWORD=your-admin-password
   ```

3. Run:
   ```bash
   ./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
   ```

Flyway runs all migrations (V1–V15) automatically on startup.

## Admin Account

Set `ADMIN_INIT_PASSWORD` (min 8 chars) before first startup. The admin is created once with `ADMIN_INIT_EMAIL` (default `admin@mymart.com`). Never commit real credentials.

## API Overview

Base URL: `/api` — all responses use the envelope `{ success, message, data, errors, timestamp }`.

| Module | Endpoints |
|---|---|
| Auth | `/auth/register`, `/auth/login`, `/auth/logout`, `/auth/forgot-password`, `/auth/reset-password`, `/auth/refresh-token`, `/auth/profile`, `/auth/change-password` |
| Products | `/products` (filters/sort/pagination), `/products/featured|trending|best-sellers|latest|offers`, `/products/search`, admin CRUD |
| Categories | `/categories`, `/categories/tree`, `/categories/featured`, admin CRUD |
| Cart | `/cart`, `/cart/items`, `/cart/coupon` |
| Orders | `/orders`, `/orders/{id}`, `/orders/{id}/tracking`, `/orders/{id}/cancel`, `/admin/orders` |
| Payments | `/payments/create`, `/payments/verify`, `/payments/refund`, `/payments/methods`, `/payments/webhook/stripe` |
| Addresses | `/addresses` CRUD + `/addresses/{id}/default` |
| Notifications | `/notifications`, `/notifications/unread-count`, `/notifications/preferences` |
| Reports | `/reports/*` (JSON) + `/reports/download/{type}` (XLSX) |
| Admin | `/admin/dashboard/*`, `/admin/customers` |

## Payment Integration

- **Sandbox (default)**: `app.payment.default-gateway=sandbox`. Create payment → verify with signature `sandbox_success_signature` or HMAC-SHA256 of `gatewayOrderId|gatewayPaymentId|SUCCESS` using `app.payment.sandbox-secret`.
- **Razorpay**: set `app.payment.razorpay.enabled=true`, `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET`.
- **Stripe**: set `app.payment.stripe.enabled=true`, `STRIPE_SECRET_KEY`, `STRIPE_WEBHOOK_SECRET`.

Server-side verification is always performed; client success flags are never trusted.

## Security Notes

- JWT access tokens (15 min default) + refresh tokens (7 days) stored hashed (SHA-256) in DB with rotation.
- Passwords hashed with BCrypt.
- Password reset tokens: single-use, 1-hour expiry, hashed storage.
- Role-based access: `ADMIN` for `/api/admin/**` and `/api/reports/**`; customers cannot access admin APIs.
- Stock decremented atomically (`UPDATE ... WHERE stock >= qty`) to prevent overselling.
- Order totals computed server-side from DB prices — client amounts are ignored.
- No stack traces or sensitive data exposed in API responses.

## Testing

```bash
./mvnw test
```

Unit tests cover JWT service, slug generation, coupon discount calculation, and product pricing logic.

## Deployment

- **Docker**: `docker build -t mymart-backend .` then run with env vars.
- **Kubernetes**: manifests in `k8s/deployment.yaml` (Deployment + Service + Ingress). Create the `mymart-secrets` secret before applying.
- **CI/CD**: GitHub Actions workflow in `.github/workflows/ci.yml` runs tests and builds the Docker image.

## Environment Variables

See `application.yml` for the full list. Key variables:

| Variable | Description |
|---|---|
| `SPRING_DATASOURCE_URL/USERNAME/PASSWORD` | MySQL connection |
| `JWT_SECRET` | JWT signing secret (min 32 bytes) |
| `JWT_ACCESS_TOKEN_EXPIRATION_MS` | Access token TTL (default 900000) |
| `JWT_REFRESH_TOKEN_EXPIRATION_MS` | Refresh token TTL (default 604800000) |
| `APP_CORS_ALLOWED_ORIGINS` | Comma-separated frontend origins |
| `ADMIN_INIT_EMAIL/PASSWORD` | Initial admin account |
| `APP_STORAGE_TYPE` | `local` or `s3` |
| `APP_PAYMENT_DEFAULT_GATEWAY` | `sandbox`, `razorpay`, or `stripe` |
| `RAZORPAY_KEY_ID/SECRET` | Razorpay credentials |
| `STRIPE_SECRET_KEY/WEBHOOK_SECRET` | Stripe credentials |
| `AWS_*` | AWS credentials/region for S3/SES/SNS |
