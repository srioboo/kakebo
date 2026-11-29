package org.sirantar.kakebo.dataio.application.service;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.sirantar.kakebo.dataio.application.dto.ParsedFile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Component
public class CsvBankFileParser {

	public ParsedFile parse(InputStream inputStream) {
		String content;
		try {
			content = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
		} catch (IOException e) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No se pudo leer el fichero CSV");
		}

		if (content.isBlank()) {
			return new ParsedFile(List.of(), List.of());
		}

		char delimiter = detectDelimiter(content);
		List<List<String>> rows = new ArrayList<>();

		try (CSVParser parser = CSVFormat.DEFAULT.builder()
			.setDelimiter(delimiter)
			.setTrim(true)
			.build()
			.parse(new StringReader(content))) {
			for (CSVRecord record : parser) {
				List<String> row = new ArrayList<>();
				record.forEach(row::add);
				rows.add(row);
			}
		} catch (IOException e) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Formato de fichero CSV no reconocido");
		}

		return BankFileRows.toParsedFile(rows);
	}

	private char detectDelimiter(String content) {
		String firstLine = content.lines().findFirst().orElse("");
		long commaCount = firstLine.chars().filter(c -> c == ',').count();
		long semicolonCount = firstLine.chars().filter(c -> c == ';').count();
		return semicolonCount > commaCount ? ';' : ',';
	}
}
