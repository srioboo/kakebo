# Implementation Plan: Importación y Exportación de Datos

**Branch**: `007-import-export-datos` | **Date**: 2026-11-27 | **Spec**: [spec.md](spec.md)
**Input**: Feature specification from `/specs/007-import-export-datos/spec.md`

## Summary

Add a new "Importar y exportar datos" screen that lets the user upload a bank movements file (CSV or `.xlsx`) and have each row classified by amount sign (negative → gasto, positive/zero → ingreso) and persisted through the existing `ExpensesService`/`IncomeService`, skipping exact duplicates and reporting invalid rows without aborting the whole file. The same screen offers a one-click export of every expense and income into a single downloadable CSV. The backend gains a new, self-contained `dataio` module (no new entities) that calls the existing expense/income services; the frontend gains a new `/datos` route following the project's existing API-layer → SSR-loader/action convention.

## Technical Context

**Language/Version**: Java 21 / Spring Boot 4 (backend); TypeScript 5 / Svelte 5 (frontend) — cross-project feature
**Primary Dependencies**: `org.apache.commons:commons-csv` (CSV read/write), `org.apache.poi:poi-ooxml` (read `.xlsx` on import) — new backend deps, justified in [research.md](research.md#finding-1--parsing-libraries-for-csv-and-excel); no new frontend npm packages (native `FormData`/`fetch`/Blob download)
**Storage**: Existing H2 (dev) / PostgreSQL (prod) — reuses `t_expenses` and `t_incomes` tables via `ExpensesService`/`IncomeService`; no new tables or migrations
**Testing**: JUnit 5 + `RestTemplate` (`@LocalServerPort` pattern) for backend; Vitest (unit) + Playwright (e2e) for frontend
**Target Platform**: Browser (SvelteKit SSR + hydration) calling a Spring Boot REST API
**Project Type**: Web application — frontend + backend, both touched in this feature
**Performance Goals**: Import/export complete within a single HTTP request/response cycle (existing frontend `fetchApi` 30s timeout); no background/async processing needed at expected bank-statement file sizes (tens to low thousands of rows)
**Constraints**: No changes to existing `/expenses` or `/incomes` endpoint contracts; no new JPA entities; export always covers full history (no year/month filter, per FR-010); upload accepted types limited to CSV and `.xlsx` (FR-002, FR-009)
**Scale/Scope**: Two new backend REST endpoints (`POST /data/import`, `GET /data/export`) in a new `dataio` module; one new frontend route (`src/routes/datos/`) with one form action and one file-download endpoint; one new nav entry in `AppRail`

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principle | Status | Notes |
|-----------|--------|-------|
| Repository Boundaries | PASS | Feature explicitly spans `kakebo-backend` and `kakebo-front`; both are updated together in this plan (new `dataio` module + new `/datos` route), per the principle's cross-project rule. |
| Hexagonal Backend Ownership | PASS | New `dataio` module stays outside `expenses/`/`income/` package boundaries; it consumes `ExpensesService`/`IncomeService` as collaborators rather than reaching into their repositories (see [research.md Finding 3 & 4](research.md)). No change to existing controllers' conventions (constructor injection, Swagger, `@CrossOrigin`). |
| Contract-Aligned Frontend | PASS | New `importBankFile`/`ImportSummary` types added to `src/lib/api.ts`; new route's `+page.server.ts` action and `+server.ts` endpoint are the only places that call them — no direct `fetch` from `+page.svelte` (see [research.md Finding 6](research.md)). |
| Verify Before Merge | PASS, with justified new dependencies | `commons-csv` and `poi-ooxml` are new to the backend toolchain; justified in [research.md Finding 1](research.md) because no existing dependency can parse `.xlsx`, and robust CSV quoting/escaping has no safe hand-rolled equivalent. Both run through `make test` / `./mvnw test` like every other backend dependency — no new build system. |
| Generated Artifacts & Localization | PASS | No Paraglide files touched directly; new user-facing strings (screen title, import summary text, error messages) go through the existing i18n message source files, not hard-coded, per the principle. |

No unjustified gate violations. The two new dependencies are the only Complexity Tracking item and are justified above and in research.md.

## Project Structure

### Documentation (this feature)

```text
specs/007-import-export-datos/
├── plan.md              # This file (/speckit.plan command output)
├── research.md          # Phase 0 output
├── data-model.md        # Phase 1 output
├── quickstart.md         # Phase 1 output
├── contracts/
│   └── data-import-export-api.md
└── tasks.md             # Phase 2 output (/speckit.tasks — not created by this command)
```

### Source Code (repository root)

```text
kakebo-backend/
└── src/main/java/org/sirantar/kakebo/
    ├── dataio/                                  ← NEW module
    │   ├── application/
    │   │   ├── dto/
    │   │   │   ├── ImportSummary.java           ← NEW
    │   │   │   └── ImportRowError.java          ← NEW
    │   │   └── service/
    │   │       ├── DataImportService.java       ← NEW: parses CSV/XLSX, classifies, dedupes, delegates to ExpensesService/IncomeService
    │   │       └── DataExportService.java       ← NEW: streams combined CSV from both services
    │   └── infrastructure/rest/
    │       └── DataIoController.java            ← NEW: POST /data/import, GET /data/export
    ├── expenses/                                 ← unchanged, consumed via ExpensesService
    └── income/                                   ← unchanged, consumed via IncomeService
    (pom.xml gains commons-csv + poi-ooxml dependencies)

kakebo-front/
└── src/
    ├── lib/
    │   ├── api.ts                                ← ADD: ImportSummary/ImportRowError types, importBankFile()
    │   └── components/layout/
    │       └── (AppRail usage in +layout.svelte) ← ADD: nav entry for /datos
    └── routes/
        ├── +layout.svelte                        ← ADD: AppRailAnchor href="/datos" title="Datos"
        └── datos/                                 ← NEW route
            ├── +page.server.ts                   ← NEW: actions.import (multipart upload → importBankFile)
            ├── +page.svelte                       ← NEW: upload form, import summary display, export link
            └── export/
                └── +server.ts                     ← NEW: GET, proxies backend /data/export as a file download
```

**Structure Decision**: Cross-project web application change. Backend adds one new, isolated hexagonal module (`dataio`) that composes the existing `expenses`/`income` application services rather than duplicating persistence logic. Frontend adds one new route following the existing `api.ts` → `+page.server.ts`/`+server.ts` convention, plus a one-line nav addition. No existing files are restructured; only `+layout.svelte` (nav) and `api.ts` (new exports) are edited outside the new files.

## Complexity Tracking

| Violation | Why Needed | Simpler Alternative Rejected Because |
|-----------|------------|---------------------------------------|
| New dependency: `org.apache.poi:poi-ooxml` | Reading `.xlsx` bank export files is explicitly required (FR-002); `.xlsx` is a zipped XML format with no safe manual parsing path in plain Java. | Rejecting Excel uploads and requiring CSV-only would reduce feature scope below what was explicitly requested by the user. |
| New dependency: `org.apache.commons:commons-csv` | Robust CSV parsing (quoted fields, embedded delimiters, varying line endings) is needed to satisfy FR-007 (report invalid rows without aborting the file) on real-world bank exports. | A hand-rolled `split(",")` parser would silently mis-parse quoted/escaped fields, producing incorrect `ImportRowError`s or corrupted amounts — directly undermining SC-004. |
