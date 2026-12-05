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
