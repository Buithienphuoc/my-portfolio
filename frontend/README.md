# Portfolio frontend (Angular 22)

`npm start` serves on http://localhost:4200 and proxies `/api` to the Play backend on :9000 (`proxy.conf.json`).
`npm run build` writes the production bundle to `dist/frontend/browser`; the Dockerfile serves it with nginx.

- `src/styles.scss` – the neon-grid theme (colors, panels with cut corners, buttons, forms, Markdown).
- `src/app/layout` – animated grid background, header, footer, AI assistant widget.
- `src/app/pages` – Home, Projects, Project detail, Logs, Post detail, Mailbox, Admin.
- `src/app/core/api.service.ts` – the only place that knows backend URLs.
