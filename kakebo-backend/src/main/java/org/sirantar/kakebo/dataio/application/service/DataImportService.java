package org.sirantar.kakebo.dataio.application.service;

import org.sirantar.kakebo.dataio.application.dto.ImportSummary;
import org.sirantar.kakebo.dataio.application.dto.ParsedFile;
import org.sirantar.kakebo.dataio.application.dto.ParsedMovement;
import org.sirantar.kakebo.expenses.application.service.ExpensesService;
import org.sirantar.kakebo.expenses.domain.model.Expenses;
import org.sirantar.kakebo.income.application.service.IncomeService;
import org.sirantar.kakebo.income.domain.model.Incomes;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

@Service
public class DataImportService {

	private final ExpensesService expensesService;
	private final IncomeService incomeService;
	private final CsvBankFileParser csvBankFileParser;
	private final ExcelBankFileParser excelBankFileParser;

	public DataImportService(
		ExpensesService expensesService,
		IncomeService incomeService,
		CsvBankFileParser csvBankFileParser,
		ExcelBankFileParser excelBankFileParser) {
		this.expensesService = expensesService;
		this.incomeService = incomeService;
		this.csvBankFileParser = csvBankFileParser;
		this.excelBankFileParser = excelBankFileParser;
	}

	public ImportSummary importFile(MultipartFile file) {
		ParsedFile parsedFile = parse(file);

		List<Expenses> existingExpenses = expensesService.getAllExpenses();
		List<Incomes> existingIncomes = incomeService.getAllIncomes();

		int nextExpenseId = existingExpenses.stream()
			.map(Expenses::getId)
			.filter(java.util.Objects::nonNull)
			.max(Integer::compareTo)
			.orElse(0) + 1;
		int nextIncomeId = existingIncomes.stream()
			.map(Incomes::getId)
			.filter(java.util.Objects::nonNull)
			.max(Integer::compareTo)
			.orElse(0) + 1;

		int importedCount = 0;
		int skippedDuplicateCount = 0;

		for (ParsedMovement movement : parsedFile.movements()) {
			if (movement.amount().signum() < 0) {
				BigDecimal absoluteAmount = movement.amount().abs();
				boolean duplicate = existingExpenses.stream().anyMatch(expense ->
					absoluteAmount.compareTo(expense.getAmount()) == 0
						&& movement.date().equals(expense.getExpenseDate())
						&& movement.name().equals(expense.getExpenseName()));
				if (duplicate) {
					skippedDuplicateCount++;
					continue;
				}

				Expenses expense = new Expenses(nextExpenseId++, absoluteAmount, movement.name(), movement.date());
				expensesService.createExpense(expense);
				existingExpenses.add(expense);
				importedCount++;
			} else {
				boolean duplicate = existingIncomes.stream().anyMatch(income ->
					movement.amount().compareTo(income.getAmount()) == 0
						&& movement.date().equals(income.getIncomeDate())
						&& movement.name().equals(income.getIncomeName()));
				if (duplicate) {
					skippedDuplicateCount++;
					continue;
				}

				Incomes income = new Incomes(nextIncomeId++, movement.amount(), movement.name(), movement.date());
				incomeService.createIncome(income);
				existingIncomes.add(income);
				importedCount++;
			}
		}

		return new ImportSummary(importedCount, skippedDuplicateCount, parsedFile.errors());
	}

	private ParsedFile parse(MultipartFile file) {
		String filename = file.getOriginalFilename() == null
			? ""
			: file.getOriginalFilename().toLowerCase(Locale.ROOT);

		try (InputStream inputStream = file.getInputStream()) {
			if (filename.endsWith(".xlsx")) {
				return excelBankFileParser.parse(inputStream);
			}
			if (filename.endsWith(".csv")) {
				return csvBankFileParser.parse(inputStream);
			}
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
				"Formato de fichero no reconocido: solo se admiten ficheros .csv o .xlsx");
		} catch (IOException e) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No se pudo leer el fichero subido");
		}
	}
}
