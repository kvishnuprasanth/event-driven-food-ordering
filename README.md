# Event-Driven Food Ordering System

> Kafka order pipeline · lossless payments · real-time tracking

A food ordering platform: customer app, restaurant partner app, an event-driven
Spring Boot backend, and a separate **lossless payment service**, built on Kafka,
Postgres and Redis.

![Java](https://img.shields.io/badge/Java_21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot_3-6DB33F?logo=springboot&logoColor=white)
![Kafka](https://img.shields.io/badge/Apache_Kafka-231F20?logo=apachekafka&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-4169E1?logo=postgresql&logoColor=white)
![Redis](https://img.shields.io/badge/Redis-DC382D?logo=redis&logoColor=white)
![React](https://img.shields.io/badge/React_18-20232A?logo=react&logoColor=61DAFB)
![TypeScript](https://img.shields.io/badge/TypeScript-3178C6?logo=typescript&logoColor=white)

## Architecture

```mermaid
flowchart LR
    CA[Customer app] --> BE
    VA[Vendor app] --> BE
    CA -- "/api/payments" --> PS
    BE[backend<br/>auth · stores · orders · kitchen] --> PG[(Postgres)]
    BE <--> K[[Kafka]]
    PS[payment-service<br/>lossless payments] --> PG
    PS --> R[(Redis)]
    PS --> K
    PS <--> RZ[Razorpay]
    BE -- "STOMP WebSocket<br/>live order status" --> VA
```

**Payments** have their own design doc covering failure handling, verified outage
tests and the hosting plan: [payment-service/README.md](payment-service/README.md).

```
apps/
  customer/     React app — browse, cart, checkout, live tracking (port 5173)
  vendor/       Restaurant partner live orders board (port 5174)
packages/
  types/        Shared TypeScript types mirroring backend DTOs
  api-client/   Axios client (one object per domain) + STOMP realtime helper
  ui/           Design tokens (Tailwind preset), base components
backend/        Spring Boot 3 service — auth, stores, orders, kitchen, notifications
payment-service/ Spring Boot 3 service — lossless payments (Postgres ledger, Kafka journal, Redis)
.github/        CI: frontend typecheck + build, backend and payment-service build, tests, Docker images
```

## Quick start

```bash
# 1. Backend infrastructure + API (see backend/README.md)
cd backend
cp .env.example .env          # set JWT_SECRET
docker compose up -d
mvn spring-boot:run           # http://localhost:8080

# 2. Payment service (optional, from the repo root in another terminal)
cd payment-service
cp .env.example .env          # same JWT_SECRET as the backend
mvn spring-boot:run           # http://localhost:8081

# 3. Frontend (from the repo root, in another terminal)
pnpm install
pnpm dev:customer             # http://localhost:5173
pnpm dev:vendor               # http://localhost:5174
```

Vite proxies `/api/payments` to payment-service and `/auth`, `/api`, `/stores`,
`/products` and `/ws` to the backend, so no CORS setup is needed locally. Override
the targets with `VITE_PAYMENT_PROXY_TARGET` and `VITE_PROXY_TARGET`.

## Frontend conventions

- pnpm + Turborepo workspace; apps consume the shared packages from source.
- API calls only through `@food-ordering/api-client`; server state via React Query.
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
Checkout; payment-service confirms payment via signed webhook. Only the public
`VITE_RAZORPAY_KEY_ID` belongs in the frontend — never the key secret.

The payment key is written to Postgres before the gateway is called, then copied
to Kafka (via a transactional outbox) and Redis, and sent to the gateway as the
receipt. Full design: [payment-service/README.md](payment-service/README.md).
