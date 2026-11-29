package org.sirantar.kakebo.dataio;

import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.sirantar.kakebo.expenses.domain.repository.ExpensesRepository;
import org.sirantar.kakebo.income.domain.repository.IncomeRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.fail;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("dev")
@TestPropertySource(properties = "spring.sql.init.mode=never")
class DataImportControllerTest {

	@LocalServerPort
	private int port;

	@Autowired
	private ExpensesRepository expensesRepository;

	@Autowired
	private IncomeRepository incomeRepository;

	private final RestTemplate restTemplate = new RestTemplate();
	private String baseUrl;

	@BeforeEach
	void setUp() {
		baseUrl = "http://localhost:" + port;
		expensesRepository.deleteAll();
		incomeRepository.deleteAll();
	}

	@Test
	void importCsv_withMixedAmounts_createsExpensesAndIncomes() {
		String csv = "fecha,concepto,importe\n"
			+ "2026-01-05,Supermercado,-45.30\n"
			+ "2026-01-07,Nomina,1500.00\n";

		var response = postMultipart(toResource(csv.getBytes(StandardCharsets.UTF_8), "movimientos.csv"));

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);

		DocumentContext ctx = JsonPath.parse(response.getBody());
		assertThat((Integer) ctx.read("$.importedCount")).isEqualTo(2);
		assertThat((Integer) ctx.read("$.skippedDuplicateCount")).isEqualTo(0);

		assertThat(expensesRepository.findByYearAndMonth(2026, 1)).hasSize(1);
		assertThat(incomeRepository.findByYearAndMonth(2026, 1)).hasSize(1);
	}

	@Test
	void importCsv_withMixedValidAndInvalidRows_reportsRowLevelErrors() {
		String csv = "fecha,concepto,importe\n"
			+ "2026-03-05,Supermercado,-45.30\n"
			+ "2026-03-07,Nomina,no-es-un-numero\n"
			+ "fecha-no-valida,Factura,-20.00\n"
			+ "2026-03-09,,10.00\n"
			+ "2026-03-10,Reembolso,30.00\n";

		var response = postMultipart(toResource(csv.getBytes(StandardCharsets.UTF_8), "movimientos.csv"));

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);

		DocumentContext ctx = JsonPath.parse(response.getBody());
		assertThat((Integer) ctx.read("$.importedCount")).isEqualTo(2);
		assertThat((Integer) ctx.read("$.skippedDuplicateCount")).isEqualTo(0);

		java.util.List<java.util.Map<String, Object>> errors = ctx.read("$.errors");
		assertThat(errors).hasSize(3);
		assertThat(errors).extracting(e -> ((Number) e.get("rowNumber")).intValue())
			.containsExactlyInAnyOrder(2, 3, 4);
		assertThat(errors).allSatisfy(e -> assertThat((String) e.get("reason")).isNotBlank());
	}

	@Test
	void importXlsx_withSameData_producesSameResult() throws Exception {
		byte[] xlsx = buildXlsx(
			new String[] { "fecha", "concepto", "importe" },
			new String[] { "2026-02-05", "Supermercado", "-45.30" },
			new String[] { "2026-02-07", "Nomina", "1500.00" });

		var response = postMultipart(toResource(xlsx, "movimientos.xlsx"));

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);

		DocumentContext ctx = JsonPath.parse(response.getBody());
		assertThat((Integer) ctx.read("$.importedCount")).isEqualTo(2);
		assertThat((Integer) ctx.read("$.skippedDuplicateCount")).isEqualTo(0);
	}

	@Test
	void importUnrecognizedFormat_returnsBadRequest() {
		try {
			postMultipart(toResource("not a bank file".getBytes(StandardCharsets.UTF_8), "movimientos.pdf"));
			fail("Expected HttpClientErrorException for unrecognized format");
		} catch (HttpClientErrorException e) {
			assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
		}
	}

	private org.springframework.http.ResponseEntity<String> postMultipart(ByteArrayResource fileResource) {
		MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
		body.add("file", fileResource);

		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.MULTIPART_FORM_DATA);
		HttpEntity<MultiValueMap<String, Object>> request = new HttpEntity<>(body, headers);

		return restTemplate.postForEntity(baseUrl + "/data/import", request, String.class);
	}

	private ByteArrayResource toResource(byte[] bytes, String filename) {
		return new ByteArrayResource(bytes) {
			@Override
			public String getFilename() {
				return filename;
			}
		};
	}

	private byte[] buildXlsx(String[] header, String[]... dataRows) throws Exception {
		try (XSSFWorkbook workbook = new XSSFWorkbook()) {
			Sheet sheet = workbook.createSheet("movimientos");
			writeRow(sheet, 0, header);
			for (int i = 0; i < dataRows.length; i++) {
				writeRow(sheet, i + 1, dataRows[i]);
			}
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			workbook.write(out);
			return out.toByteArray();
		}
	}

	private void writeRow(Sheet sheet, int rowIndex, String[] values) {
		Row row = sheet.createRow(rowIndex);
		for (int i = 0; i < values.length; i++) {
			row.createCell(i).setCellValue(values[i]);
		}
	}
}
