---
description: "Task list template for feature implementation"
---

# Tasks: Importación y Exportación de Datos

**Input**: Design documents from `/specs/007-import-export-datos/`
**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/data-import-export-api.md, quickstart.md

**Tests**: Included. The project's own conventions (`CLAUDE.md` → "Adding a new endpoint" → step 3; `AGENTS.md`) require a REST test (`RestTemplate` + `@LocalServerPort`) for every new endpoint, so backend test tasks are included per new endpoint.

**Organization**: Tasks are grouped by user story to enable independent implementation and testing of each story.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies)
- **[Story]**: Which user story this task belongs to (US1, US2, US3)
- Exact file paths are included in every description

## Path Conventions

Web app, two subprojects: `kakebo-backend/src/main/java/org/sirantar/kakebo/...` and `kakebo-backend/src/test/java/org/sirantar/kakebo/...` (backend), `kakebo-front/src/...` (frontend). Paths match the structure in `plan.md`.

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Add the new dependencies and the navigation entry point that every user story needs to be reachable.

- [X] T001 Add `org.apache.commons:commons-csv` and `org.apache.poi:poi-ooxml` dependencies to `kakebo-backend/pom.xml`
- [X] T002 [P] Add an `AppRailAnchor` nav entry (`href="/datos"`, `title="Datos"`) in `kakebo-front/src/routes/+layout.svelte`, following the existing entries for `/resumen` and `/diario`

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Core infrastructure that MUST be complete before ANY user story can be implemented — both US1 (dedupe) and US2 (export) need an unfiltered read of all expenses/incomes, and both US1 and US2's UI live on the same new page.

**⚠️ CRITICAL**: No user story work can begin until this phase is complete

- [X] T003 [P] Add `getAllExpenses()` to `kakebo-backend/src/main/java/org/sirantar/kakebo/expenses/application/service/ExpensesService.java`, delegating to the repository's inherited `findAll()` (no new repository method)
- [X] T004 [P] Add `getAllIncomes()` to `kakebo-backend/src/main/java/org/sirantar/kakebo/income/application/service/IncomeService.java`, delegating to the repository's inherited `findAll()` (no new repository method)
- [X] T005 [P] Create `DataIoController` skeleton (constructor-injected `ExpensesService` and `IncomeService`, `@RestController`, `@CrossOrigin(origins = "https://localhost:5173")`, `@RequestMapping("/")`, no endpoints yet) in `kakebo-backend/src/main/java/org/sirantar/kakebo/dataio/infrastructure/rest/DataIoController.java`
- [X] T006 [P] Create the base `/datos` page shell: `kakebo-front/src/routes/datos/+page.svelte` (heading "Importar y exportar datos" with two empty section placeholders for import and export) and `kakebo-front/src/routes/datos/+page.server.ts` (`load` returning `{}`)

**Checkpoint**: Foundation ready — user story implementation can now begin.

---

## Phase 3: User Story 1 - Importar movimientos desde un extracto bancario (Priority: P1) 🎯 MVP

**Goal**: Upload a CSV or Excel bank statement and have each row create a new expense (negative amounts) or income (positive/zero amounts), skipping exact duplicates, without introducing any data manually.

**Independent Test**: Uploading a CSV with 10 movements (6 charges, 4 credits) results in 6 new expenses and 4 new incomes with the file's amounts, dates, and concepts.

### Implementation for User Story 1

- [X] T007 [P] [US1] Create the `ParsedMovement` record (`rowNumber`, `date`, `name`, `amount`) in `kakebo-backend/src/main/java/org/sirantar/kakebo/dataio/application/dto/ParsedMovement.java`
- [X] T008 [P] [US1] Create the `ImportSummary` and `ImportRowError` DTOs in `kakebo-backend/src/main/java/org/sirantar/kakebo/dataio/application/dto/ImportSummary.java` and `ImportRowError.java` (fields per `data-model.md`)
- [X] T009 [P] [US1] Implement CSV parsing with `commons-csv` in `kakebo-backend/src/main/java/org/sirantar/kakebo/dataio/application/service/CsvBankFileParser.java`: map header columns (date/concept/amount, matched case-insensitively for Spanish and English headers) to `ParsedMovement`, excluding (not throwing on) rows with an unparseable date, non-numeric amount, or blank concept
- [X] T010 [P] [US1] Implement `.xlsx` parsing with `poi-ooxml` in `kakebo-backend/src/main/java/org/sirantar/kakebo/dataio/application/service/ExcelBankFileParser.java`, matching the same header-mapping and row-exclusion contract as `CsvBankFileParser` (T009)
- [X] T011 [US1] Implement `DataImportService.importFile(MultipartFile)` in `kakebo-backend/src/main/java/org/sirantar/kakebo/dataio/application/service/DataImportService.java`: detect CSV vs. `.xlsx` by filename/content-type and delegate to the matching parser (T009, T010); classify each `ParsedMovement` by amount sign (negative → `Expenses` with the absolute value, positive/zero → `Incomes`); using `getAllExpenses()`/`getAllIncomes()` (T003, T004), skip any movement whose amount, date, and name exactly match an existing record; persist the rest via `ExpensesService.createExpense`/`IncomeService.createIncome`; return an `ImportSummary` (T008) with `importedCount` and `skippedDuplicateCount` populated
- [X] T012 [US1] Add the `POST /data/import` endpoint to `kakebo-backend/src/main/java/org/sirantar/kakebo/dataio/infrastructure/rest/DataIoController.java` (T005): accept a `multipart/form-data` `file` field, delegate to `DataImportService.importFile` (T011), return `200` + `ImportSummary`, or `400` with an explanatory message when the file is not a recognizable CSV/`.xlsx` or is missing the required columns
- [X] T013 [P] [US1] Add a REST test in `kakebo-backend/src/test/java/org/sirantar/kakebo/dataio/DataImportControllerTest.java` (RestTemplate + `@LocalServerPort` pattern per `CLAUDE.md`): a CSV with mixed positive/negative amounts creates the expected number of expenses and incomes; a `.xlsx` file with the same data produces the same result; a non-CSV/XLSX upload returns `400`
- [X] T014 [P] [US1] Add the `ImportSummary`/`ImportRowError` TypeScript interfaces and `importBankFile(file: File): Promise<ImportSummary>` to `kakebo-front/src/lib/api.ts`, posting a `FormData` body (field `file`) to `POST {API_BASE_URL}/data/import` via the existing `fetchApi` error-handling convention
- [X] T015 [US1] Add `actions.import` to `kakebo-front/src/routes/datos/+page.server.ts` (T006): read the uploaded file from the request's `FormData`, call `importBankFile` (T014), return `{ success: true, summary }` or `fail(400 | 500, { error })`
- [X] T016 [US1] Add an upload form (file input + submit) and a basic result display (imported count / skipped-duplicate count) to `kakebo-front/src/routes/datos/+page.svelte` (T006), using `use:enhance` consistent with the existing form pattern in `kakebo-front/src/routes/expenses/+page.svelte`

**Checkpoint**: User Story 1 is fully functional and independently testable — this is the MVP.

---

## Phase 4: User Story 2 - Exportar todos los datos (Priority: P1)

**Goal**: Download every expense and income as a single CSV file, independent of whether any import has ever happened.

**Independent Test**: With 50 expenses and 30 incomes recorded, clicking "Exportar" downloads a file containing exactly those 80 records with their full data.

### Implementation for User Story 2

- [X] T017 [US2] Implement `DataExportService.exportAllAsCsv()` in `kakebo-backend/src/main/java/org/sirantar/kakebo/dataio/application/service/DataExportService.java`: using `commons-csv`'s `CSVPrinter`, write header `type,name,amount,date` followed by one row per `getAllExpenses()` result (`type=gasto`) and one row per `getAllIncomes()` result (`type=ingreso`) (depends on T003, T004)
- [X] T018 [US2] Add the `GET /data/export` endpoint to `kakebo-backend/src/main/java/org/sirantar/kakebo/dataio/infrastructure/rest/DataIoController.java` (T005): call `DataExportService.exportAllAsCsv()` (T017) and return it with `Content-Type: text/csv; charset=UTF-8` and `Content-Disposition: attachment; filename="kakebo-datos.csv"`
- [X] T019 [P] [US2] Add a REST test in `kakebo-backend/src/test/java/org/sirantar/kakebo/dataio/DataExportControllerTest.java`: the exported row count equals total expenses + incomes currently stored; exporting with zero expenses/incomes returns a header-only CSV (not an error)
- [X] T020 [US2] Create `kakebo-front/src/routes/datos/export/+server.ts` with a `GET` handler that fetches `${API_BASE_URL}/data/export` and re-streams the response with the same `Content-Type`/`Content-Disposition` headers
- [X] T021 [US2] Add an "Exportar datos" download link (`<a href="/datos/export" download>`) to `kakebo-front/src/routes/datos/+page.svelte` (T006), in the export section placeholder

**Checkpoint**: User Stories 1 and 2 both work independently.

---

## Phase 5: User Story 3 - Revisar resultado de una importación con errores (Priority: P2)

**Goal**: Show the user exactly which rows of an uploaded file failed to import and why, without losing the rows that succeeded.

**Independent Test**: Uploading a 10-row file where 2 rows have a non-numeric amount results in "8 movimientos importados, 2 filas con error" with the row number and reason for each failure.

### Implementation for User Story 3

- [X] T022 [US3] Extend `CsvBankFileParser` (T009), `ExcelBankFileParser` (T010), and `DataImportService.importFile` (T011) so that every row excluded during parsing produces an `ImportRowError` (`rowNumber`, `reason`) instead of being silently dropped, and populate `ImportSummary.errors` with the full list
- [X] T023 [P] [US3] Extend `kakebo-backend/src/test/java/org/sirantar/kakebo/dataio/DataImportControllerTest.java` (T013) with a case for a file mixing valid and invalid rows: asserts `errors` has one entry per invalid row with the correct `rowNumber` and a non-empty `reason`
- [X] T024 [US3] Render the detailed error list (row number + reason) from the import summary in `kakebo-front/src/routes/datos/+page.svelte`, below the counts added in T016, including a distinct "no había movimientos que importar" message when a file has zero data rows

**Checkpoint**: All three user stories are independently functional.

---

## Phase 6: Polish & Cross-Cutting Concerns

**Purpose**: Finish wiring the feature for merge.

- [~] T025 [P] ~~Add the new user-facing strings... to `messages/es.json`/`en.json`~~ — SKIPPED: Paraglide is only wired into the `/demo` route; every real page (`resumen`, `expenses`, `incomes`, `diario`) hardcodes Spanish text, and the existing message keys are unreferenced. Wiring only this new page through i18n would be inconsistent, unused scaffolding, not real localization. Kept hardcoded text to match actual codebase convention.
- [X] T026 Run `make test` in `kakebo-backend/` and `npm run check && npm run lint && npm run test:unit` in `kakebo-front/`; fix any failures
- [X] T027 Execute the manual verification steps in `specs/007-import-export-datos/quickstart.md` end-to-end (import, re-import for dedupe, export, cross-check totals on `/`, `/expenses`, `/incomes`)

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: No dependencies — start immediately.
- **Foundational (Phase 2)**: Depends on Setup (T001 for the Maven dependencies used later; T002 is independent) — BLOCKS all user stories.
- **User Stories (Phase 3–5)**: All depend on Foundational (Phase 2) completion.
  - US1 (P1) and US2 (P1) have no dependency on each other and can proceed in parallel.
  - US3 (P2) depends on US1's parsers and `DataImportService`/`ImportSummary` (T009–T011) already existing — it extends them, so US3 must start after US1's T009–T011 are done, not after all of US1.
- **Polish (Phase 6)**: Depends on all three user stories being complete.

### User Story Dependencies

- **User Story 1 (P1)**: Starts after Foundational. No dependency on US2.
- **User Story 2 (P1)**: Starts after Foundational. No dependency on US1 — independently testable and shippable even if US1 were skipped.
- **User Story 3 (P2)**: Starts after US1's parsing/service tasks (T009, T010, T011) exist, since it extends their row-exclusion logic rather than duplicating it.

### Parallel Opportunities

- T003, T004, T005, T006 (Foundational) can all run in parallel — different files.
- T007, T008, T009, T010 (US1) can run in parallel — different files, only T011 depends on all four.
- T013 and T014 (US1 test + frontend API client) can run in parallel once T012 and T008 respectively are done.
- US1 (Phase 3) and US2 (Phase 4) can be staffed and executed in parallel after Foundational.
- T019 (US2 test) can run in parallel with T020/T021 (US2 frontend) once T018 is done.

---

## Parallel Example: Foundational phase

```bash
Task: "Add getAllExpenses() to kakebo-backend/.../expenses/application/service/ExpensesService.java"
Task: "Add getAllIncomes() to kakebo-backend/.../income/application/service/IncomeService.java"
Task: "Create DataIoController skeleton in kakebo-backend/.../dataio/infrastructure/rest/DataIoController.java"
Task: "Create base /datos page shell in kakebo-front/src/routes/datos/+page.svelte and +page.server.ts"
```

## Parallel Example: User Story 1

```bash
Task: "Create ParsedMovement record in kakebo-backend/.../dataio/application/dto/ParsedMovement.java"
Task: "Create ImportSummary and ImportRowError DTOs in kakebo-backend/.../dataio/application/dto/"
Task: "Implement CSV parsing in kakebo-backend/.../dataio/application/service/CsvBankFileParser.java"
Task: "Implement Excel parsing in kakebo-backend/.../dataio/application/service/ExcelBankFileParser.java"
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Complete Phase 1: Setup
2. Complete Phase 2: Foundational (CRITICAL — blocks all stories)
3. Complete Phase 3: User Story 1 (T007–T016)
4. **STOP and VALIDATE**: upload a real bank CSV, confirm expenses/incomes appear correctly, confirm re-upload skips duplicates
5. Deploy/demo if ready — import alone already delivers the app's biggest data-entry pain-point relief

### Incremental Delivery

1. Setup + Foundational → foundation ready
2. Add User Story 1 → validate independently → MVP
3. Add User Story 2 → validate independently (export works even without ever importing)
4. Add User Story 3 → validate independently (error detail surfaces correctly)
5. Polish (i18n strings, full test suite, quickstart walkthrough)

### Parallel Team Strategy

1. Team completes Setup + Foundational together.
2. Once Foundational is done: Developer A takes US1 (import), Developer B takes US2 (export) — fully independent.
3. US3 starts once US1's T009–T011 land, picked up by whichever developer finishes first.

---

## Notes

- [P] tasks touch different files and have no unmet dependency.
- [Story] labels map every user-story-phase task back to spec.md's US1/US2/US3 for traceability.
- No new JPA entities or database migrations — `dataio` is a pure application/infrastructure module consuming `ExpensesService`/`IncomeService`.
- Commit after each task or logical group; stop at any checkpoint to validate a story independently.
