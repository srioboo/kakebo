package org.sirantar.kakebo.dataio.infrastructure.rest;

import io.swagger.v3.oas.annotations.Operation;
import org.sirantar.kakebo.dataio.application.dto.ImportSummary;
import org.sirantar.kakebo.dataio.application.service.DataExportService;
import org.sirantar.kakebo.dataio.application.service.DataImportService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
@CrossOrigin(origins = "${kakebo.cors.allowed-origins:https://localhost:5173}")
@RequestMapping("/")
public class DataIoController {

	private final DataImportService dataImportService;
	private final DataExportService dataExportService;

	public DataIoController(DataImportService dataImportService, DataExportService dataExportService) {
		this.dataImportService = dataImportService;
		this.dataExportService = dataExportService;
	}

	@PostMapping(path = "/data/import")
	@Operation(summary = "Import bank movements", description = "Upload a CSV or Excel bank statement; classifies rows by amount sign and persists them as expenses or incomes, skipping exact duplicates")
	public ResponseEntity<ImportSummary> importData(@RequestParam("file") MultipartFile file) {
		if (file.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El fichero subido está vacío");
		}
		ImportSummary summary = dataImportService.importFile(file);
		return ResponseEntity.ok(summary);
	}

	@GetMapping(path = "/data/export")
	@Operation(summary = "Export all data", description = "Download every expense and income as a single CSV file")
	public ResponseEntity<String> exportData() {
		String csv = dataExportService.exportAllAsCsv();
		return ResponseEntity.ok()
			.contentType(MediaType.valueOf("text/csv; charset=UTF-8"))
			.header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"kakebo-datos.csv\"")
			.body(csv);
	}
}
