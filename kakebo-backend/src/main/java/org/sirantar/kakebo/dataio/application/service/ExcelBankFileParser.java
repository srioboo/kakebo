package org.sirantar.kakebo.dataio.application.service;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.sirantar.kakebo.dataio.application.dto.ParsedFile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

@Component
public class ExcelBankFileParser {

	public ParsedFile parse(InputStream inputStream) {
		List<List<String>> rows = new ArrayList<>();

		try (Workbook workbook = WorkbookFactory.create(inputStream)) {
			Sheet sheet = workbook.getSheetAt(0);
			DataFormatter formatter = new DataFormatter();
			for (Row row : sheet) {
				List<String> cells = new ArrayList<>();
				int lastColumn = row.getLastCellNum();
				for (int i = 0; i < lastColumn; i++) {
					Cell cell = row.getCell(i);
					cells.add(cell == null ? "" : formatter.formatCellValue(cell));
				}
				rows.add(cells);
			}
		} catch (Exception e) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Formato de fichero Excel no reconocido");
		}

		return BankFileRows.toParsedFile(rows);
	}
}
