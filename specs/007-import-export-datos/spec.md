# Feature Specification: Importación y Exportación de Datos

**Feature Branch**: `007-import-export-datos`
**Created**: 2026-11-27
**Status**: Draft
**Input**: User description: "quiero tener una sección de importación y exportación de datos, de forma que pueda por ejmplo subir un csv o un excel con datos del banco y actualizar los gastos y los ingresos. Al exportar se exportaría todos los datos de ingresos y gastos"

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Importar movimientos desde un extracto bancario (Priority: P1) 🎯 MVP

Como usuario, quiero subir un fichero CSV o Excel con el extracto de movimientos de mi banco, para registrar de golpe todos mis gastos e ingresos del periodo sin tener que introducirlos uno a uno.

**Why this priority**: Es el valor principal del feature — ahorra al usuario la introducción manual de cada movimiento, que es la mayor fricción actual de la app.

**Independent Test**: Subiendo un CSV con 10 movimientos (6 cargos y 4 abonos), al finalizar la importación existen 6 gastos y 4 ingresos nuevos en la app con los importes, fechas y conceptos del fichero.

**Acceptance Scenarios**:

1. **Given** el usuario está en la sección de importación/exportación, **When** selecciona un fichero CSV válido con movimientos bancarios y confirma la importación, **Then** el sistema crea un gasto por cada movimiento con importe negativo y un ingreso por cada movimiento con importe positivo.
2. **Given** el usuario sube un fichero Excel (.xlsx) con el mismo formato de columnas, **When** confirma la importación, **Then** el resultado es idéntico al de subir un CSV equivalente.
3. **Given** un fichero con movimientos cuyo importe, fecha y concepto coinciden exactamente con un gasto o ingreso ya existente, **When** se importa, **Then** esos movimientos se omiten y no se crean duplicados.
4. **Given** una importación completada, **When** el usuario consulta las pantallas General, Gastos e Ingresos del periodo correspondiente, **Then** los nuevos movimientos aparecen reflejados en los totales.

---

### User Story 2 - Exportar todos los datos (Priority: P1)

Como usuario, quiero exportar todos mis gastos e ingresos registrados a un fichero, para tener una copia de mis datos o analizarlos fuera de la aplicación.

**Why this priority**: Es el segundo valor explícito del feature y es independiente de la importación: un usuario puede querer exportar sin haber importado nunca.

**Independent Test**: Con 50 gastos y 30 ingresos registrados en total, al pulsar "Exportar" se descarga un fichero que contiene exactamente esos 80 registros con sus datos completos.

**Acceptance Scenarios**:

1. **Given** el usuario está en la sección de importación/exportación, **When** pulsa "Exportar datos", **Then** se descarga un fichero con todos los gastos y todos los ingresos registrados en la aplicación, sin filtrar por periodo.
2. **Given** no hay ningún gasto ni ingreso registrado, **When** el usuario exporta, **Then** se descarga un fichero válido con cabeceras pero sin filas de datos (sin error).
3. **Given** un fichero exportado, **When** se inspeccionan sus columnas, **Then** cada fila indica claramente si el movimiento es un gasto o un ingreso, junto con su importe, concepto y fecha.

---

### User Story 3 - Revisar resultado de una importación con errores (Priority: P2)

Como usuario, quiero ver un resumen claro de qué movimientos se importaron correctamente y cuáles no se pudieron procesar, para corregir el fichero original si es necesario sin perder los datos válidos.

**Why this priority**: Mejora la confianza del usuario en la función de importación, pero el feature ya aporta valor sin esta pantalla de detalle (la importación básica de la US1 ya ocurre).

**Independent Test**: Subiendo un fichero de 10 filas donde 2 tienen un importe no numérico, el resultado muestra "8 movimientos importados, 2 filas con error" con el detalle de qué filas fallaron y por qué.

**Acceptance Scenarios**:

1. **Given** un fichero con filas válidas e inválidas mezcladas, **When** se importa, **Then** las filas válidas se registran como gastos o ingresos y las filas inválidas se listan en un resumen de errores indicando el número de fila y el motivo.
2. **Given** un fichero con todas las filas válidas, **When** se importa, **Then** el resumen de resultado indica el número total de movimientos importados y no muestra ningún error.
3. **Given** un fichero vacío o sin filas de datos, **When** se intenta importar, **Then** el sistema informa de que no había movimientos que importar, sin crear nada.

---

### Edge Cases

- ¿Qué ocurre si el fichero subido no es un CSV ni un Excel válido (formato no reconocido o corrupto)? El sistema rechaza el fichero completo con un mensaje de error claro, sin intentar interpretarlo.
- ¿Qué ocurre si una fila tiene un importe de exactamente 0? Se trata como ingreso (no negativo), registrándose como tal.
- ¿Qué ocurre si el fichero no incluye las columnas mínimas esperadas (fecha, concepto, importe)? Se rechaza el fichero completo indicando qué columnas faltan.
- ¿Qué ocurre si el usuario importa el mismo fichero dos veces seguidas? La segunda importación no crea duplicados (ver FR-006): todos los movimientos se detectan como ya existentes y se omiten.
- ¿Qué ocurre si dos movimientos legítimamente distintos tienen el mismo importe, fecha y concepto (coincidencia real, no duplicado)? Se tratan como duplicados y el segundo se omite; es una limitación conocida del criterio de coincidencia exacta.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: El sistema DEBE ofrecer una sección de "Importar y exportar datos" accesible desde la navegación principal de la aplicación.
- **FR-002**: El sistema DEBE permitir al usuario seleccionar y subir un fichero en formato CSV o Excel (.xlsx) con movimientos bancarios.
- **FR-003**: El sistema DEBE interpretar cada fila del fichero subido como un movimiento con, al menos, fecha, concepto/descripción e importe.
- **FR-004**: El sistema DEBE clasificar cada movimiento según el signo de su importe: importe negativo se registra como gasto (con el valor absoluto del importe); importe positivo o cero se registra como ingreso.
- **FR-005**: El sistema DEBE crear un registro de gasto o ingreso por cada movimiento válido del fichero, reutilizando el mismo almacenamiento que los gastos e ingresos introducidos manualmente.
- **FR-006**: Antes de crear un movimiento, el sistema DEBE comprobar si ya existe un gasto o ingreso con el mismo importe, misma fecha y mismo concepto; si existe, el movimiento del fichero se omite y no se duplica.
- **FR-007**: Cuando una fila del fichero no se pueda interpretar (importe no numérico, fecha no válida, columna obligatoria vacía), el sistema DEBE excluir esa fila de la importación sin interrumpir el procesado del resto de filas válidas.
- **FR-008**: Al finalizar una importación, el sistema DEBE mostrar un resumen con el número de movimientos importados correctamente, el número de movimientos omitidos por ser duplicados, y el número y detalle de filas con error (número de fila y motivo).
- **FR-009**: Cuando el fichero subido no tiene un formato reconocible (no es CSV ni Excel válido) o le faltan las columnas mínimas requeridas, el sistema DEBE rechazar el fichero completo antes de importar nada y mostrar un mensaje de error claro indicando el motivo.
- **FR-010**: El sistema DEBE ofrecer una acción de "Exportar datos" que genere un fichero descargable con todos los gastos y todos los ingresos registrados en la aplicación, sin aplicar ningún filtro de periodo.
- **FR-011**: El fichero exportado DEBE incluir, por cada movimiento, al menos: tipo de movimiento (gasto o ingreso), concepto, importe y fecha.
- **FR-012**: El sistema DEBE permitir exportar aunque no existan gastos ni ingresos registrados, generando un fichero válido con cabeceras y sin filas de datos.
- **FR-013**: Los movimientos importados DEBEN quedar disponibles de inmediato en las pantallas General, Gastos e Ingresos, incluyendo en los cálculos de totales por periodo.

### Key Entities *(include if feature involves data)*

- **Movimiento importado**: Representación intermedia de cada fila del fichero subido, con fecha, concepto e importe (con signo), antes de clasificarse como gasto o ingreso.
- **Gasto** *(existente)*: Registro con importe, nombre/concepto y fecha; los movimientos importados con importe negativo se guardan aquí.
- **Ingreso** *(existente)*: Registro con importe, nombre/concepto y fecha; los movimientos importados con importe positivo o cero se guardan aquí.
- **Resumen de importación**: Resultado de una operación de importación, con el número de movimientos importados, omitidos por duplicado, y filas con error (incluyendo número de fila y motivo del error).
- **Fichero exportado**: Documento descargable que contiene todos los gastos e ingresos existentes, con tipo, concepto, importe y fecha por fila.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Un usuario puede importar un extracto bancario de 50 movimientos y verlos reflejados como gastos e ingresos en menos de 1 minuto, sin introducir ningún dato manualmente.
- **SC-002**: El 100% de los movimientos con importe, fecha y concepto idénticos a un registro ya existente se omiten en una reimportación, sin generar duplicados.
- **SC-003**: El 100% de las exportaciones generan un fichero que contiene exactamente el mismo número de filas que la suma de gastos e ingresos existentes en ese momento.
- **SC-004**: Cuando un fichero de importación contiene filas inválidas, el usuario puede identificar qué filas fallaron y por qué sin necesidad de inspeccionar el fichero original fuera de la aplicación.
- **SC-005**: Subir un fichero con un formato no soportado produce un mensaje de error comprensible en menos de 5 segundos, sin dejar datos parciales importados.

## Assumptions

- El fichero de importación incluye, como mínimo, columnas identificables de fecha, concepto/descripción e importe; no se asume un formato de banco concreto, pero sí estas tres columnas mínimas.
- El criterio de duplicado es la coincidencia exacta de importe, fecha y concepto; no se usan umbrales de similitud ni coincidencia parcial.
- La exportación cubre todo el histórico de gastos e ingresos (fuera de alcance filtrar por periodo al exportar, ver sección "Fuera de Alcance").
- Los formatos de fichero soportados para importar son CSV y Excel (.xlsx); no se asume soporte de otros formatos (PDF, OFX, etc.) salvo que se solicite explícitamente.
- Las categorías de gasto/ingreso no forman parte del modelo de datos actual (ver `Expenses`/`Incomes`), por lo que la importación no asigna categoría a los movimientos.

## Fuera de Alcance

- Edición o conciliación manual de movimientos importados antes de confirmarlos (el usuario revisa el resumen después de importar, no antes).
- Filtrar la exportación por periodo, categoría o tipo de movimiento — se exporta siempre el histórico completo.
- Importación desde formatos distintos de CSV/Excel (PDF, OFX, conexión bancaria directa/open banking).
- Detección de duplicados "difusa" (importes o fechas aproximados, conceptos similares pero no idénticos).
- Reversión o deshacer de una importación ya confirmada.
