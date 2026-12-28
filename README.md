# MyMart — Full-Stack E-Commerce Platform

A production-style e-commerce application built as a **Spring Boot microservices backend** with a **React single-page frontend**, an **API Gateway**, and **MySQL** persistence.

## Repository Layout

```
MajorProject/
├── frontend/                  # React 19 + Vite + TailwindCSS 4 SPA
└── mymart-microservices/      # Spring Boot microservices (Maven multi-module)
    ├── api-gateway/           # Spring Cloud Gateway (port 8080)
    ├── service-registry/      # Eureka service discovery
    ├── config-server/         # Centralized configuration
    ├── identity-service/      # Auth, users, addresses, sellers (port 8081)
    ├── catalog-service/       # Categories, products, reviews, uploads (port 8082)
    ├── commerce-service/      # Cart, wishlist, orders, payments, coupons (port 8083)
    ├── platform-service/      # Notifications, banners, announcements, reports (port 8087)
    ├── common-library/        # Shared DTOs, security, exceptions, Feign interceptors
    └── observability/         # Monitoring/observability stack
```

## Tech Stack

| Layer | Technology |
|---|---|
| Frontend | React 19, Vite, Redux Toolkit, React Router v7, TailwindCSS 4, Axios, Swiper, react-toastify, lucide-react |
| Backend | Java 21, Spring Boot 3.x, Spring Security (JWT), Spring Data JPA, Flyway, Feign clients |
| Infra | MySQL 8, Eureka, Spring Cloud Gateway, Kafka (notifications), Maven |

## Quick Start

### Prerequisites

- Java 21+, Maven 3.9+
- Node.js 20+, npm
- MySQL 8 running locally
- Kafka + Zookeeper (for notification events; optional for basic flows)

### Backend

```powershell
cd mymart-microservices
# Copy .env and set DB_PASSWORD / JWT_SECRET / ADMIN_INIT_PASSWORD
mvn spring-boot:run -pl service-registry     # terminal 1
mvn spring-boot:run -pl config-server        # terminal 2
mvn spring-boot:run -pl api-gateway          # terminal 3
mvn spring-boot:run -pl identity-service     # terminal 4
mvn spring-boot:run -pl catalog-service      # terminal 5
mvn spring-boot:run -pl commerce-service     # terminal 6
mvn spring-boot:run -pl platform-service     # terminal 7
```

Or build everything once: `mvn clean install`

### Frontend

```powershell
cd frontend
npm install
npm run dev        # http://localhost:5173
```

## Test Credentials (verified working)

| Role | Email | Password |
|---|---|---|
| Admin | `admin@mymart.com` | `admin123` |
| Seller | `seller.demo@mymart.com` | `Seller@123` |
| Customer | `customer.demo@mymart.com` | `Customer@123` |

## Key Features

### Customer
- Product browsing, search, filters, categories, product details, reviews
- Cart, wishlist, checkout, orders, addresses, profile
- Announcement ticker + promotional banner carousel on homepage
- Dark mode, responsive layout, skeleton loaders, scroll-reveal animations

### Seller
- Seller registration (`POST /api/sellers/register`) with admin approval workflow
- Seller profile management (`/api/sellers/me`)

### Admin
- Dashboard, categories, products, orders, customers, reports
- **Banners** (`/admin/banners`) — CRUD, image upload, scheduling, display order
- **Announcements** (`/admin/announcements`) — CRUD, categories, priority, scheduling
- Coupons, inventory, payments, email settings, payment gateway settings

## API Overview (via gateway `http://localhost:8080`)

| Path | Service | Access |
|---|---|---|
| `/api/auth/**`, `/api/users/**`, `/api/addresses/**`, `/api/sellers/**` | identity-service | mixed |
| `/api/categories/**`, `/api/products/**`, `/api/reviews/**`, `/api/uploads/**` | catalog-service | mixed |
| `/api/cart/**`, `/api/wishlist/**`, `/api/orders/**`, `/api/payments/**`, `/api/admin/coupons/**` | commerce-service | mixed |
| `/api/notifications/**`, `/api/banners`, `/api/announcements`, `/api/admin/**`, `/api/reports/**` | platform-service | mixed |
| `/uploads/**` | catalog-service | public static files |

Public (no auth): `/api/auth/login`, `/api/auth/register`, `/api/banners`, `/api/announcements`, `/api/products`, `/api/categories`, `/uploads/**`.

Admin-only: everything under `/api/admin/**` requires `ROLE_ADMIN`.

## Database

Each service owns its schema (`mymart_identity_db`, `mymart_catalog_db`, `mymart_commerce_db`, `mymart_platform_db`, etc.). Flyway migrations live in each service's `src/main/resources/db/migration`.

Notable migrations:
- `platform-service` `V3__banners_announcements.sql` — `banners` + `announcements` tables

## Frontend Structure

```
src/
├── components/
│   ├── common/        # ProductCard, CategoryCard, Skeleton, Reveal, SearchBar...
│   ├── home/          # BannerCarousel (Swiper), AnnouncementTicker (marquee)
│   └── layout/        # Header (glassmorphism), Footer, AdminSidebar
├── pages/
│   ├── customer/      # HomePage, ProductListingPage, CheckoutPage, ...
│   ├── admin/         # BannerManagement, AnnouncementManagement, ...
│   └── auth/          # Login, Register, Forgot/Reset password, VerifyEmail
├── services/api/      # Axios-based API clients per domain
├── store/slices/      # Redux Toolkit slices (auth, cart, products, categories)
└── routes/AppRoutes.jsx
```

## Scripts

| Command | Purpose |
|---|---|
| `npm run dev` | Vite dev server (frontend) |
| `npm run build` | Production build |
| `npm run lint` | ESLint (react-hooks v7 rules) |
| `mvn clean install` | Build all backend modules |
| `mvn spring-boot:run -pl <module>` | Run a single service |

## Notes & Known Gaps

- **Seller dashboard UI** does not exist yet — seller features are backend + admin pages only.
- Banner images are stored via the shared upload endpoint (`/api/uploads/images?directory=banners`), not in the DB.
- `xlsx`/`exceljs` were removed as unused deps; `npm audit` is clean.
