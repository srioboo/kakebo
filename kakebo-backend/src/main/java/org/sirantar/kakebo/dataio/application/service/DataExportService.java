package org.sirantar.kakebo.dataio.application.service;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.sirantar.kakebo.expenses.application.service.ExpensesService;
import org.sirantar.kakebo.expenses.domain.model.Expenses;
import org.sirantar.kakebo.income.application.service.IncomeService;
import org.sirantar.kakebo.income.domain.model.Incomes;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.StringWriter;
import java.io.UncheckedIOException;

@Service
public class DataExportService {

	private static final String[] HEADER = { "type", "name", "amount", "date" };

	private final ExpensesService expensesService;
	private final IncomeService incomeService;

	public DataExportService(ExpensesService expensesService, IncomeService incomeService) {
		this.expensesService = expensesService;
		this.incomeService = incomeService;
	}

	public String exportAllAsCsv() {
		StringWriter writer = new StringWriter();
		try (CSVPrinter printer = new CSVPrinter(writer, CSVFormat.DEFAULT.builder().setHeader(HEADER).build())) {
			for (Expenses expense : expensesService.getAllExpenses()) {
				printer.printRecord("gasto", expense.getExpenseName(), expense.getAmount(), expense.getExpenseDate());
			}
			for (Incomes income : incomeService.getAllIncomes()) {
				printer.printRecord("ingreso", income.getIncomeName(), income.getAmount(), income.getIncomeDate());
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		return writer.toString();
	}
}
