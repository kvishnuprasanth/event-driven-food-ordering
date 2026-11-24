# SmartFood

A food ordering platform: customer app, restaurant partner app, and an event-driven
Spring Boot backend on Kafka, Postgres and Redis.

```
apps/
  customer/     React app — browse, cart, checkout, live tracking (port 5173)
  vendor/       Restaurant partner live orders board (port 5174)
packages/
  types/        Shared TypeScript types mirroring backend DTOs
  api-client/   Axios client (one object per domain) + STOMP realtime helper
  ui/           Design tokens (Tailwind preset), base components
backend/        Spring Boot 3 service — auth, stores, orders, kitchen, notifications
.github/        CI: frontend typecheck + build, backend build + Docker image
```

## Quick start

```bash
# 1. Backend infrastructure + API (see backend/README.md)
cd backend
cp .env.example .env          # set JWT_SECRET
docker compose up -d
mvn spring-boot:run           # http://localhost:8080

# 2. Frontend (from the repo root, in another terminal)
pnpm install
pnpm dev:customer             # http://localhost:5173
pnpm dev:vendor               # http://localhost:5174
```

Vite proxies `/auth`, `/api`, `/stores`, `/products` and `/ws` to the backend, so no
CORS setup is needed locally. Override the target with `VITE_PROXY_TARGET`.

## Frontend conventions

- pnpm + Turborepo workspace; apps consume the shared packages from source.
- API calls only through `@smartfood/api-client`; server state via React Query.
- Client state (auth, cart) in persisted Zustand stores under `src/store`.
- Colors come from CSS variables in `packages/ui/src/globals.css`; light and dark
  share the same tokens. Primary is orange `#F97316`.
- Pages are lazy-loaded and live in `src/pages/<area>/<Name>Page.tsx`.

## Backend conventions

- Secrets only via environment variables (`backend/.env` locally, never committed).
- Database schema is owned by Flyway migrations; Hibernate only validates.
- Orders flow through Kafka (`order-events`, `order-status`) with dead-letter topics.

## Payments

Checkout generates one `Idempotency-Key` per attempt and reuses it on retries, so
the payment service can't double-charge. The browser only opens Razorpay
Checkout; the backend confirms payment via webhook. Only the public
`VITE_RAZORPAY_KEY_ID` belongs in the frontend — never the key secret.
