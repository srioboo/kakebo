package org.sirantar.kakebo.expenses.application.service;

import org.sirantar.kakebo.expenses.domain.model.Expenses;
import org.sirantar.kakebo.expenses.domain.repository.ExpensesRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class ExpensesService {

	private final ExpensesRepository expensesRepository;

	public ExpensesService(ExpensesRepository expensesRepository) {
		this.expensesRepository = expensesRepository;
	}

	public List<Expenses> getExpenses(int year, int month) {
		return expensesRepository.findByYearAndMonth(year, month);
	}

	public List<Expenses> getAllExpenses() {
		List<Expenses> result = new ArrayList<>();
		expensesRepository.findAll().forEach(result::add);
		return result;
	}

	public Expenses getExpenseById(Long id) {
		Optional<Expenses> expenses = expensesRepository.findById(id);
		return expenses.orElse(new Expenses());
	}

	public Expenses createExpense(Expenses expenses) {
		return expensesRepository.save(expenses);
	}

	public Expenses updateExpense(Long id, Expenses expenses) {
		Optional<Expenses> existingExpense = expensesRepository.findById(id);
		if (existingExpense.isPresent()) {
			Expenses expense = existingExpense.get();
			if (expenses.getAmount() != null) {
				expense.setAmount(expenses.getAmount());
			}
			if (expenses.getExpenseName() != null) {
				expense.setExpenseName(expenses.getExpenseName());
			}
			if (expenses.getExpenseDate() != null) {
				expense.setExpenseDate(expenses.getExpenseDate());
			}
			return expensesRepository.save(expense);
		}
		return null;
	}

	public void deleteExpense(Long id) {
		expensesRepository.deleteById(id);
	}
}
