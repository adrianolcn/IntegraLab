# IntegraLab Frontend

Single-page application built with React 19, TypeScript, Vite, Tailwind CSS, React Router, i18next, and `@xyflow/react`.

## Local development

Requires Node.js 20.19+, 22.13+, or 24+.

```bash
npm ci
npm run dev
```

Vite serves the app at `http://localhost:5173`. During development, API requests default to `http://localhost:8080`; set `VITE_API_BASE_URL` to override it.

## Validation

```bash
npm run validate:theory
npm run lint
npm run build
```

The build output is written to `dist/`. Production deployments that use a separate backend must set `VITE_API_BASE_URL` at build time.

## Browser tests

Install Chromium once:

```bash
npx playwright install chromium
npm run test:e2e
```

This suite uses controlled API responses. It covers navigation, mobile controls, labels, mission submission and sandbox progress, including invalid JSON, network failures and failed progress saves.

The real integration suite requires a backend with migrations through V26 and a disposable PostgreSQL database. Set `APP_CORS_ALLOWED_ORIGINS=http://127.0.0.1:4174` when starting that backend, alongside its database and JWT variables. Then run:

```bash
E2E_API_BASE_URL=http://127.0.0.1:8080 npm run test:e2e:integration
```

The configuration passes that API URL to Vite and starts the frontend on port 4174. It exercises registration, theory, quiz, sandbox, mission completion and another login, checking persistence, scenario JSON and repeated XP awards. It creates a unique test account and leaves it in the test database.

Run both browser suites sequentially: Vite permits one dev process per checkout. Reports are separated under `test-results/interface` and `test-results/integration`. `Learning Integration CI` provisions its own PostgreSQL and backend.

The development script uses Vite's `runner` config loader to read the TypeScript config on supported Node versions without native type stripping.
