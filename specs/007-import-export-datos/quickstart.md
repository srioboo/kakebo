# Quickstart: Importación y Exportación de Datos

**Branch**: `007-import-export-datos`

## Backend

```bash
cd kakebo-backend
./mvnw spring-boot:run -Dspring.profiles.active=dev
```

Swagger UI: `http://localhost:9090/swagger-ui.html` — new `/data/import` and `/data/export` operations should appear under a "data-io-controller" group.

### Manual test — import

```bash
cat > /tmp/movimientos.csv <<'EOF'
fecha,concepto,importe
2026-01-05,Supermercado,-45.30
2026-01-07,Nómina,1500.00
2026-01-10,Supermercado,-45.30
EOF

curl -F "file=@/tmp/movimientos.csv" http://localhost:9090/data/import
```

Expected on first run: `importedCount: 3`, `skippedDuplicateCount: 0` — all three rows are distinct (two expenses on different dates, one income). Run the same command a second time: expect `importedCount: 0`, `skippedDuplicateCount: 3` — every row now matches an already-persisted record, demonstrating safe re-import (SC-002).

### Manual test — export

```bash
curl -o /tmp/kakebo-datos.csv http://localhost:9090/data/export
cat /tmp/kakebo-datos.csv
```

Expected: header `type,name,amount,date` followed by one row per expense/income currently in the database (SC-003).

## Frontend

```bash
cd kakebo-front
npm run dev
```

1. Open `http://localhost:5173/datos`.
2. Upload the CSV from above via the import form → see the import summary (imported / skipped / errors) rendered on the page (US3).
3. Click "Exportar datos" → browser downloads `kakebo-datos.csv` (US2).
4. Navigate to `/`, `/expenses`, `/incomes` for the imported period and confirm the new movements appear in the totals (FR-013).

## Verification commands

```bash
cd kakebo-backend && make test
cd kakebo-front && npm run check && npm run lint && npm run test:unit
```
