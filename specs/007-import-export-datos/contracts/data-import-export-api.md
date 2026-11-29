# Contract: Data Import/Export REST API

**Branch**: `007-import-export-datos` | **Date**: 2026-11-27

New endpoints added to `kakebo-backend`, exposed by a new `DataIoController` under `org.sirantar.kakebo.dataio.infrastructure.rest`. Both endpoints carry `@CrossOrigin(origins = "https://localhost:5173")` per project convention.

## `POST /data/import`

Upload a bank movements file (CSV or `.xlsx`) and import valid rows as expenses/incomes.

**Request**: `multipart/form-data`, field name `file`.

| Field | Type | Required | Notes |
|-------|------|----------|-------|
| `file` | binary (CSV or XLSX) | yes | Must contain columns identifiable as date, concept/description, amount |

**Response `200 OK`** (`application/json`):

```json
{
  "importedCount": 8,
  "skippedDuplicateCount": 1,
  "errors": [
    { "rowNumber": 4, "reason": "importe no numérico" }
  ]
}
```

**Response `400 Bad Request`** — file is not a recognizable CSV/Excel file, or is missing required columns (FR-009):

```json
{ "message": "Formato de fichero no reconocido o columnas obligatorias ausentes (fecha, concepto, importe)" }
```

**Behavior**:
- Rows with unparseable date/amount or blank concept are excluded and reported in `errors`, not aborting the rest of the file (FR-007).
- A row whose amount, date, and concept exactly match an existing expense/income is counted in `skippedDuplicateCount` and not re-created (FR-006).
- Negative amounts are created as expenses (absolute value); positive or zero amounts are created as incomes (FR-004).
- An empty file (no data rows) returns `200 OK` with all counters at `0` and an empty `errors` array — not a `400`.

---

## `GET /data/export`

Download all expenses and incomes as a single CSV file.

**Request**: no parameters — always exports the full history (FR-010), no year/month filter.

**Response `200 OK`**:
- `Content-Type: text/csv; charset=UTF-8`
- `Content-Disposition: attachment; filename="kakebo-datos.csv"`
- Body: CSV with header `type,name,amount,date` followed by one row per expense and per income (FR-011). Header-only body when there is no data (FR-012).

---

## Frontend-facing contract (`kakebo-front`)

### `src/lib/api.ts` additions

```ts
export interface ImportRowError {
  rowNumber: number;
  reason: string;
}

export interface ImportSummary {
  importedCount: number;
  skippedDuplicateCount: number;
  errors: ImportRowError[];
}

export async function importBankFile(file: File): Promise<ImportSummary>;
```

`importBankFile` posts a `FormData` body (field `file`) to `POST {API_BASE_URL}/data/import` and returns the parsed `ImportSummary`; throws `ApiError` on a non-2xx response, matching the existing `fetchApi` error-handling convention.

### `src/routes/datos/+page.server.ts`

```ts
export const actions = {
  import: async ({ request }) => { /* reads multipart FormData, calls importBankFile, returns { success, summary } or fail(400/500, { error }) */ }
};
```

### `src/routes/datos/export/+server.ts`

```ts
export const GET: RequestHandler = async () => {
  // fetches `${API_BASE_URL}/data/export`, re-streams the CSV response
  // with the same Content-Type / Content-Disposition headers
};
```
