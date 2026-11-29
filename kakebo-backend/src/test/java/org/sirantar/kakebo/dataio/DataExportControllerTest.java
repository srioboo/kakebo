package org.sirantar.kakebo.dataio;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.sirantar.kakebo.expenses.domain.model.Expenses;
import org.sirantar.kakebo.expenses.domain.repository.ExpensesRepository;
import org.sirantar.kakebo.income.domain.model.Incomes;
import org.sirantar.kakebo.income.domain.repository.IncomeRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("dev")
@TestPropertySource(properties = "spring.sql.init.mode=never")
class DataExportControllerTest {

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
	void exportData_withRecords_returnsOneRowPerExpenseAndIncome() {
		expensesRepository.save(new Expenses(1, BigDecimal.valueOf(45.30), "Supermercado",
			LocalDateTime.of(2026, 1, 5, 0, 0)));
		incomeRepository.save(new Incomes(1, BigDecimal.valueOf(1500), "Nomina",
			LocalDateTime.of(2026, 1, 7, 0, 0)));

		var response = restTemplate.getForEntity(baseUrl + "/data/export", String.class);

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
		assertThat(response.getHeaders().getFirst("Content-Disposition")).contains("attachment");

		String[] lines = response.getBody().strip().split("\r\n");
		assertThat(lines).hasSize(3);
		assertThat(lines[0]).isEqualTo("type,name,amount,date");
		assertThat(lines[1]).contains("gasto", "Supermercado");
		assertThat(lines[2]).contains("ingreso", "Nomina");
	}

	@Test
	void exportData_withNoRecords_returnsHeaderOnly() {
		var response = restTemplate.getForEntity(baseUrl + "/data/export", String.class);

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
		assertThat(response.getBody().strip()).isEqualTo("type,name,amount,date");
	}
}
