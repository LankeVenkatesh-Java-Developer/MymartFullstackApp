# MyMart — Razorpay Payment Gateway Integration

## Overview

MyMart supports online payments via **Razorpay** (UPI, cards, net banking, wallets) plus Cash on Delivery.
Gateway credentials are managed from the **Admin → Payment Gateway** dashboard — no code changes or restarts needed to switch keys or toggle the gateway.

## Architecture

- **Backend**: Spring Boot + JPA + Flyway. Payment gateway abstraction (`PaymentGateway`) with `RazorpayPaymentGateway` implementation resolving credentials at runtime from the `payment_gateway_settings` table (env-var fallback).
- **Frontend**: React + Vite. Razorpay Checkout.js loaded on demand during checkout; admin pages for gateway settings and payment management.
- **Security**: Key secret and webhook secret stored AES-256-GCM encrypted (`payment_crypto` key derived from `PAYMENT_ENCRYPTION_KEY`/`JWT_SECRET`). Secrets are never returned by APIs. Webhook signatures verified with HMAC-SHA256; events are idempotent via `payment_webhook_events.event_id` unique constraint.

## Database (Flyway V20)

- `payment_gateway_settings` — single-row Razorpay config (singleton enforced by check constraint).
- `payment_gateway_settings_audit` — audit trail of config changes.
- `payment_refunds` — refund records linked to payments.
- `payment_webhook_events` — webhook event log with idempotency.
- `payments` — added `signature_verified` column; status enum extended (`REFUND_PENDING`, `PARTIALLY_REFUNDED`, `REFUNDED`).

## Configuration

### Environment variables (optional fallback / bootstrap)

| Variable | Purpose |
|---|---|
| `RAZORPAY_KEY_ID` | Razorpay Key ID (test: `rzp_test_...`, live: `rzp_live_...`) |
| `RAZORPAY_KEY_SECRET` | Razorpay Key Secret |
| `RAZORPAY_WEBHOOK_SECRET` | Secret configured in Razorpay webhook settings |
| `PAYMENT_ENCRYPTION_KEY` | Key for encrypting stored secrets (defaults to `JWT_SECRET`) |

### Admin setup (recommended)

1. Log in as admin → **Payment Gateway** (`/admin/payment-gateway`).
2. Enter Key ID + Key Secret, set environment (TEST/LIVE), currency, transaction limits, and enabled payment methods.
3. Save, then **Test Connection**.
4. Enable the gateway.
5. In the Razorpay dashboard, add webhook URL `https://<your-domain>/api/webhooks/razorpay` with events: `payment.captured`, `payment.failed`, `refund.created`, `refund.processed`, `refund.failed`. Copy the webhook secret into the settings page.

## API endpoints

### Public
- `GET /api/payments/gateway-config` — enabled gateways, key ID, currency, methods (no secrets).
- `GET /api/payments/methods` — available payment methods.
- `POST /api/webhooks/razorpay` — Razorpay webhook receiver (signature-verified, idempotent).

### Customer (authenticated)
- `POST /api/payments/create-order` — initiate payment (idempotent per order+gateway).
- `POST /api/payments/verify` — verify Razorpay signature + confirm captured status.
- `GET /api/payments/my-transactions` — customer's payment history.
- `GET /api/payments/{id}`, `GET /api/payments/order/{orderId}`, `GET /api/payments/{id}/status`.

### Admin (`hasRole('ADMIN')`)
- `GET/PUT/POST /api/admin/payment-gateway/settings` — read/update config (secrets write-only).
- `PATCH /api/admin/payment-gateway/toggle?enabled=` — enable/disable gateway.
- `POST /api/admin/payment-gateway/test-connection` — validate credentials.
- `GET /api/admin/payments` — paginated payments (filters: status, method, search, date range).
- `GET /api/admin/payments/statistics` — KPIs (totals, revenue, refunds, success rate).
- `GET /api/admin/payments/{id}` — payment detail.
- `POST /api/admin/payments/{id}/refund` — initiate refund (full or partial).

## Payment lifecycle

`PENDING → SUCCESS | FAILED`, `SUCCESS → REFUND_PENDING → PARTIALLY_REFUNDED | REFUNDED`.
Webhooks reconcile statuses asynchronously; signature verification happens both at checkout (`/payments/verify`) and via webhook.

## Testing

```bash
cd Backend
./mvnw test
```

Payment tests cover encryption round-trip, webhook signature verification, gateway config resolution, and webhook idempotency (16 tests).

## Frontend pages

- `/admin/payment-gateway` — Razorpay configuration, test connection, audit history.
- `/admin/payments` — transaction dashboard: KPIs, filters, detail view, refunds, CSV export.
- `/checkout` — Razorpay Checkout.js integration with COD fallback.
