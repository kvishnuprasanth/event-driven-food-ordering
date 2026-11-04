# SmartFood Frontend

pnpm + Turborepo monorepo.

```
apps/
  customer/     React app — browse, cart, checkout, live tracking (port 5173)
  vendor/       Restaurant partner live orders board (port 5174)
packages/
  types/        Shared TypeScript types mirroring backend DTOs
  api-client/   Axios client (one object per domain) + STOMP realtime helper
  ui/           Design tokens (Tailwind preset), base components
```

## Run

```bash
pnpm install
cp apps/customer/.env.example apps/customer/.env   # optional
pnpm dev:customer     # http://localhost:5173
pnpm dev:vendor       # http://localhost:5174
```

The backend is expected on `http://localhost:8080`; Vite proxies `/auth`, `/api`,
`/stores`, `/products` and `/ws` to it. Override with `VITE_PROXY_TARGET`.

## Conventions

- API calls only through `@smartfood/api-client`; server state via React Query.
- Client state (auth, cart) in persisted Zustand stores under `src/store`.
- Colors come from CSS variables in `packages/ui/src/globals.css`; light and dark
  share the same tokens. Primary is orange `#F97316`.
- Pages are lazy-loaded and live in `src/pages/<area>/<Name>Page.tsx`.

## Payments

Checkout generates one `Idempotency-Key` per attempt and reuses it on retries, so
the payment service can't double-charge. The browser only opens Razorpay
Checkout; the backend confirms payment via webhook. Only the public
`VITE_RAZORPAY_KEY_ID` belongs here — never the key secret.
