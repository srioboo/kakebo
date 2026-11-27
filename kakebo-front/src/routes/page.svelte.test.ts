import { describe, test, expect } from 'vitest';
import '@testing-library/jest-dom/vitest';
import { render, screen } from '@testing-library/svelte';
import Page from './+page.svelte';

describe('/+page.svelte', () => {
	test('should render resumen e items de ingresos y gastos', () => {
		render(Page, {
			data: {
				incomes: [{ id: 1, incomeName: 'Nomina', amount: 1200, incomeDate: '2026-04-01' }],
				expenses: [{ id: 10, expenseName: 'Alquiler', amount: 600, expenseDate: '2026-04-02' }],
				year: 2026,
				month: 4,
			},
		});

		expect(
			screen.getByRole('heading', { level: 2, name: 'Resumen mensual · Abril 2026' }),
		).toBeInTheDocument();
		expect(screen.getByText('Nomina')).toBeInTheDocument();
		expect(screen.getByText('Alquiler')).toBeInTheDocument();
	});
});
