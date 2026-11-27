package org.sirantar.kakebo.expenses.application.dto;

import org.sirantar.kakebo.expenses.domain.model.Expenses;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class ExpenseDTO {

	private final Integer id;
	private final BigDecimal amount;
	private final String expenseName;
	private final LocalDateTime expenseDate;

	public ExpenseDTO(Integer id, BigDecimal amount, String expenseName, LocalDateTime expenseDate) {
		this.id = id;
		this.amount = amount;
		this.expenseName = expenseName;
		this.expenseDate = expenseDate;
	}

	public static ExpenseDTO fromEntity(Expenses expense) {
		return new ExpenseDTO(expense.getId(), expense.getAmount(), expense.getExpenseName(),
			expense.getExpenseDate());
	}

	public Integer getId() {
		return id;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public String getExpenseName() {
		return expenseName;
	}

	public LocalDateTime getExpenseDate() {
		return expenseDate;
	}
}
