package org.sirantar.kakebo.dataio.application.service;

import org.sirantar.kakebo.dataio.application.dto.ImportRowError;
import org.sirantar.kakebo.dataio.application.dto.ParsedFile;
import org.sirantar.kakebo.dataio.application.dto.ParsedMovement;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Shared row-to-ParsedMovement interpretation for bank files, regardless of whether the raw
 * rows came from a CSV or an Excel sheet — both parsers reduce to the same List&lt;List&lt;String&gt;&gt;
 * shape and hand off to this class.
 */
final class BankFileRows {

	private static final Set<String> DATE_HEADERS = Set.of("fecha", "date");
	private static final Set<String> NAME_HEADERS =
		Set.of("concepto", "concept", "descripcion", "descripción", "description", "name");
	private static final Set<String> AMOUNT_HEADERS = Set.of("importe", "amount", "cantidad");

	private static final List<DateTimeFormatter> DATE_ONLY_FORMATS = List.of(
		DateTimeFormatter.ofPattern("yyyy-MM-dd"),
		DateTimeFormatter.ofPattern("dd/MM/yyyy"),
		DateTimeFormatter.ofPattern("dd-MM-yyyy"));

	private BankFileRows() {
	}

	static ParsedFile toParsedFile(List<List<String>> rows) {
		if (rows.isEmpty()) {
			return new ParsedFile(List.of(), List.of());
		}

		List<String> header = rows.get(0);
		int dateColumn = findColumn(header, DATE_HEADERS);
		int nameColumn = findColumn(header, NAME_HEADERS);
		int amountColumn = findColumn(header, AMOUNT_HEADERS);

		if (dateColumn < 0 || nameColumn < 0 || amountColumn < 0) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
				"Formato de fichero no reconocido o columnas obligatorias ausentes (fecha, concepto, importe)");
		}

		List<ParsedMovement> movements = new ArrayList<>();
		List<ImportRowError> errors = new ArrayList<>();

		for (int rowNumber = 1; rowNumber < rows.size(); rowNumber++) {
			List<String> row = rows.get(rowNumber);

			String rawName = cell(row, nameColumn);
			if (rawName == null || rawName.isBlank()) {
				errors.add(new ImportRowError(rowNumber, "concepto vacío"));
				continue;
			}

			LocalDateTime date = parseDate(cell(row, dateColumn));
			if (date == null) {
				errors.add(new ImportRowError(rowNumber, "fecha no válida"));
				continue;
			}

			BigDecimal amount = parseAmount(cell(row, amountColumn));
			if (amount == null) {
				errors.add(new ImportRowError(rowNumber, "importe no numérico"));
				continue;
			}

			movements.add(new ParsedMovement(rowNumber, date, rawName.trim(), amount));
		}

		return new ParsedFile(movements, errors);
	}

	private static String cell(List<String> row, int index) {
		return index < row.size() ? row.get(index) : null;
	}

	private static int findColumn(List<String> header, Set<String> candidates) {
		for (int i = 0; i < header.size(); i++) {
			String normalized = header.get(i) == null ? "" : header.get(i).trim().toLowerCase(Locale.ROOT);
			if (candidates.contains(normalized)) {
				return i;
			}
		}
		return -1;
	}

	private static BigDecimal parseAmount(String raw) {
		if (raw == null || raw.isBlank()) {
			return null;
		}
		String cleaned = raw.trim().replace("€", "").replace(" ", "");
		boolean hasComma = cleaned.contains(",");
		boolean hasDot = cleaned.contains(".");
		if (hasComma && hasDot) {
			if (cleaned.lastIndexOf(',') > cleaned.lastIndexOf('.')) {
				cleaned = cleaned.replace(".", "").replace(",", ".");
			} else {
				cleaned = cleaned.replace(",", "");
			}
		} else if (hasComma) {
			cleaned = cleaned.replace(",", ".");
		}
		try {
			return new BigDecimal(cleaned);
		} catch (NumberFormatException e) {
			return null;
		}
	}

	private static LocalDateTime parseDate(String raw) {
		if (raw == null || raw.isBlank()) {
			return null;
		}
		String trimmed = raw.trim();
		try {
			return LocalDateTime.parse(trimmed);
		} catch (DateTimeParseException ignored) {
			// not an ISO date-time; fall through to date-only formats below
		}
		for (DateTimeFormatter formatter : DATE_ONLY_FORMATS) {
			try {
				return LocalDate.parse(trimmed, formatter).atStartOfDay();
			} catch (DateTimeParseException ignored) {
				// try next format
			}
		}
		return null;
	}
}
