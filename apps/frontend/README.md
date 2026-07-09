# Frontend

React 18 + TypeScript + Vite + Tailwind. Redux Toolkit holds auth tokens in
memory (never localStorage — see `src/app/store.ts` for the reasoning),
React Query handles server state, React Hook Form + Zod handle form
validation.

## Run locally

```bash
npm install
cp .env.example .env   # set VITE_API_BASE_URL if not using the default gateway port
npm run dev
```

## Scripts

- `npm run dev` — Vite dev server (http://localhost:5173)
- `npm run build` — type-check (`tsc -b`) then production build
- `npm run test` — Vitest unit tests
- `npm run lint` — ESLint

## Structure

```
src/
  api/           # axios client with auth header + refresh-on-401 interceptor
  app/           # Redux store + typed hooks
  components/    # small reusable UI primitives
  features/      # auth/ and profile/ — API calls, Zod schemas, Redux slices
  pages/         # route-level components
  routes/        # ProtectedRoute guard
```
