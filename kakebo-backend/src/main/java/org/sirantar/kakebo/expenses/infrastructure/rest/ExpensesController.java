package org.sirantar.kakebo.expenses.infrastructure.rest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import org.sirantar.kakebo.expenses.application.dto.ExpenseDTO;
import org.sirantar.kakebo.expenses.application.service.ExpensesService;
import org.sirantar.kakebo.expenses.domain.model.Expenses;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;

@RestController
@CrossOrigin(origins = "${kakebo.cors.allowed-origins:https://localhost:5173}")
@RequestMapping("/")
public class ExpensesController {

	private final ExpensesService expensesService;

	@Autowired
	public ExpensesController(ExpensesService expensesService) {
		this.expensesService = expensesService;
	}

	@GetMapping(path = "/expenses")
	@Operation(summary = "Get expenses by period", description = "Retrieve expenses for a given year and month; defaults to current month when omitted")
	public ResponseEntity<Iterable<Expenses>> getExpenses(
		@RequestParam(required = false)
		@Parameter(description = "Year (e.g. 2026). Defaults to current year.") Integer year,
		@RequestParam(required = false)
		@Parameter(description = "Month 1–12. Defaults to current month.") Integer month) {

		if (month != null && (month < 1 || month > 12)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid month: must be between 1 and 12");
		}
		if (year != null && year < 2000) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid year: must be >= 2000");
		}

		LocalDate now = LocalDate.now();
		int effectiveYear = year != null ? year : now.getYear();
		int effectiveMonth = month != null ? month : now.getMonthValue();

		return ResponseEntity.ok(expensesService.getExpenses(effectiveYear, effectiveMonth));
	}

	@GetMapping(path = "/expenses/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
	@Operation(summary = "Get one determined expense", description = "Get all the data related with the expense given in the parameter")
	public ResponseEntity<ExpenseDTO> getExpenseById(
		@PathVariable
		@Parameter(name = "id", description = "Value of the expense identifier", example = "1")
		Long id) {
		Expenses expense = expensesService.getExpenseById(id);
		return ResponseEntity.ok(ExpenseDTO.fromEntity(expense));
	}

	@PostMapping(path = "/expenses", consumes = MediaType.APPLICATION_JSON_VALUE)
	@Operation(summary = "Create a new expense", description = "Create and persist a new expense")
	public ResponseEntity<Expenses> createExpense(@RequestBody Expenses expenses) {
		Expenses createdExpense = expensesService.createExpense(expenses);
		return ResponseEntity.status(HttpStatus.CREATED).body(createdExpense);
	}

	@PutMapping(path = "/expenses/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
	@Operation(summary = "Update an existing expense", description = "Update the data of an existing expense")
	public ResponseEntity<Expenses> updateExpense(
		@PathVariable
		@Parameter(name = "id", description = "Value of the expense identifier", example = "1")
		Long id,
		@RequestBody Expenses expenses) {
		Expenses updatedExpense = expensesService.updateExpense(id, expenses);
		if (updatedExpense != null) {
			return ResponseEntity.ok(updatedExpense);
		}
		return ResponseEntity.notFound().build();
	}

	@DeleteMapping(path = "/expenses/{id}")
	@Operation(summary = "Delete an expense", description = "Delete an expense by its identifier")
	public ResponseEntity<Void> deleteExpense(
		@PathVariable
		@Parameter(name = "id", description = "Value of the expense identifier", example = "1")
		Long id) {
		expensesService.deleteExpense(id);
		return ResponseEntity.noContent().build();
	}
}
