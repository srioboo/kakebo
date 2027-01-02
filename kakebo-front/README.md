# Kakebo Front

> Repository docs: `../docs/README.md` — primary project documentation and API contract (`../docs/api-contract.md`).

Frontend de Kakebo construido con SvelteKit 2, Svelte 5, TailwindCSS 4 y Paraglide (i18n).

## Flujo principal (npm)

### Instalar dependencias

```bash
npm install
```

### Desarrollo

```bash
npm run dev
```

### Build y preview

```bash
npm run build
npm run preview
```

### Calidad y tests

```bash
npm run check
npm run lint
npm run format
npm run test:unit
npm run test:e2e
```

## Variable de entorno

Para consumir datos reales, define `VITE_API_BASE_URL` en `.env.local` (en Docker/produccion se usa `API_BASE_URL` en runtime) (usada por `src/lib/api.ts` para `/incomes` y `/expenses`).

