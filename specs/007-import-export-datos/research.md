# Research: Importación y Exportación de Datos

**Branch**: `007-import-export-datos` | **Date**: 2026-11-27

## Finding 1 — Parsing libraries for CSV and Excel

**Decision**: Add `org.apache.commons:commons-csv` for CSV parsing and `org.apache.poi:poi-ooxml` for `.xlsx` parsing/generation to `kakebo-backend/pom.xml`.

**Rationale**: The constitution's Verify Before Merge principle forbids new tooling unless the current toolchain cannot cover the requirement. Plain Java has no safe way to parse `.xlsx` (a zipped XML format) — a dedicated library is unavoidable. For CSV, a hand-rolled `String.split(",")` breaks on quoted fields, embedded commas, and different line endings, which real bank exports routinely contain; a well-tested parser is justified to satisfy FR-007 (report invalid rows without crashing on malformed input) and FR-009 (reject unrecognizable files cleanly) without writing bespoke parsing/escaping logic. Both libraries are industry-standard, actively maintained, and Spring-Boot-compatible (no servlet/version conflicts with Spring Boot 4 / Java 21).

**Alternatives considered**:
- Hand-rolled CSV split — rejected: fails on quoted/escaped fields, no row-level error reporting for free.
- `OpenCSV` instead of Commons CSV — equivalent capability; Commons CSV chosen for Apache-license consistency with the already-implicit Apache ecosystem (POI) and simpler streaming API.
- `jxls` / other Excel libraries — rejected: heavier, template-oriented, built for report generation rather than reading arbitrary bank exports.

---

## Finding 2 — Movement classification (income vs. expense)

**Decision**: Classify by the sign of the parsed amount — negative → expense (stored as absolute value), positive or zero → income. Resolved during `/speckit.specify` clarification.

**Rationale**: This is the universal convention in bank statement exports (a single "importe"/"amount" column with sign) and requires no extra input from the user or extra column in the file.

---

## Finding 3 — Duplicate detection strategy

**Decision**: Before persisting a parsed movement, check whether an `Expenses`/`Incomes` record already exists with the same amount, same date, and same name; skip the movement if found. Resolved during `/speckit.specify` clarification.

**Rationale**: Enables safe re-import of the same bank statement (e.g., overlapping date ranges in successive exports) without manual deduplication by the user, per FR-006 and SC-002.

**Implementation approach**: Add a thin `getAllExpenses()` / `getAllIncomes()` method to the existing `ExpensesService` / `IncomeService` (each simply wraps the repository's inherited `CrudRepository.findAll()` — no new repository interface method needed) and compare parsed rows against the full in-memory list for exact amount+date+name matches. The same two methods are also reused by the export feature (Finding 5), so this is a single, small, shared addition to each service rather than two separate mechanisms. This keeps `expenses/` and `income/` repository ports unchanged (Hexagonal Backend Ownership principle) — the new `dataio` module only consumes the existing application-service surface, it does not reach into repositories directly, and the services only grow by one delegating method each.

**Alternatives considered**:
- New `existsByAmountAndNameAndDate` repository method on both repositories — rejected: `CrudRepository.findAll()` already exists for free; adding a bespoke query method would widen the repository port for no real benefit at this data scale (a kakebo user's lifetime expense/income history is small enough to hold in memory).
- Per-month fetching via the existing `getExpenses(year, month)` / `getIncomes(year, month)` — rejected in favor of `getAllExpenses()`/`getAllIncomes()` once it became clear the export feature (Finding 5) needs the same "everything, unfiltered" data — one shared method pair avoids building two different data-access paths for the same underlying need.

---

## Finding 4 — New backend module boundary

**Decision**: Create a new top-level package `org.sirantar.kakebo.dataio` (own `application/service` and `infrastructure/rest` layers; no new JPA entity, no `domain/model`) that depends on the existing `ExpensesService` and `IncomeService` as collaborators, mirroring how `expenses/` and `income/` are isolated siblings today.

**Rationale**: Keeps cross-cutting import/export logic out of `expenses/` and `income/`, preserving their isolation (Hexagonal Backend Ownership). The module has no entity of its own — `ImportSummary` and the parsed-row intermediate type are plain DTOs, not persisted.

**Alternatives considered**:
- Adding import/export endpoints directly onto `ExpensesController`/`IncomeController` — rejected: an import touches both entities in one request/response, which doesn't fit either controller's single-entity responsibility, and would blur the boundary the constitution requires.

---

## Finding 5 — Export format

**Decision**: Export produces a single CSV file containing all expenses and all incomes, with a `type` column (`gasto` | `ingreso`) distinguishing the two. No `.xlsx` export in this iteration.

**Rationale**: The user's request only requires the export to be readable outside the app ("tener una copia... o analizarlos fuera de la aplicación"); CSV opens natively in Excel/Sheets and is far simpler to stream from the backend than generating a styled workbook. Import still supports both CSV and Excel (explicitly requested by the user for bank files, which commonly come as `.xlsx`), but export only needs one universally-compatible format to satisfy the spec's acceptance criteria (FR-010–FR-012). This keeps the POI dependency usage asymmetric (read-only for `.xlsx`), which is the narrower, lower-risk use of that library.

**Alternatives considered**:
- Also offering `.xlsx` export — deferred: no requirement in the spec calls for a styled/native Excel export; CSV satisfies every FR/SC for export. Can be added later without changing the contract (adding a `?format=xlsx` query param is additive).

---

## Finding 6 — Frontend upload and download pattern

**Decision**: New SvelteKit route `kakebo-front/src/routes/datos/`. Import is a form `action` (`actions.import`) that reads a `multipart/form-data` upload from the request and forwards it to a new `importBankFile(file: File)` function in `src/lib/api.ts`, which `POST`s a `FormData` body to the backend (no `Content-Type` header set manually, so the browser/runtime sets the correct multipart boundary). Export is exposed as a `GET` SvelteKit `+server.ts` endpoint (`/datos/export`) that proxies the backend CSV response — the frontend route re-streams the backend's `text/csv` response with a `Content-Disposition: attachment` header, keeping `VITE_API_BASE_URL` server-side only (never exposed to the browser), consistent with the existing API boundary. The page links to `/datos/export` with a plain `<a href="/datos/export" download>`.

**Rationale**: Matches the existing project convention (`src/lib/api.ts` → `+page.server.ts`/`+server.ts`, no direct `fetch` from components) while fitting the two request shapes SvelteKit supports well: form actions for mutations (import), and a dedicated endpoint for a GET-triggered file download (export) — SvelteKit form actions return JSON/`ActionResult`, not raw file bytes, so a plain `+server.ts` GET route is the idiomatic way to stream a downloadable file through the same-origin boundary.

**Alternatives considered**:
- Returning the CSV bytes from a form action — rejected: SvelteKit actions serialize through `use:enhance`/JSON, not suited for binary/file downloads.
- Direct `fetch(API_BASE_URL)` from the Svelte component — rejected: bypasses the project's API-boundary convention and leaks the backend base URL to the browser.
