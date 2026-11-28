import { describe, expect, it } from '@jest/globals';

import { parseGoalText, planGoal, projectCompletion } from '@/lib/goals';
import { monthlyInsights, monthlySeries, spendingByCategory } from '@/lib/insights';
import { Transaction } from '@/lib/types';

const TODAY = '2026-11-27';

const tx = (partial: Partial<Transaction>): Transaction => ({
  id: Math.random().toString(),
  type: 'saida',
  amount: 10,
  date: '2026-11-10',
  description: 'Teste',
  categoryId: 'outros',
  source: 'manual',
  createdAt: '2026-11-10T00:00:00Z',
  ...partial,
});

describe('planGoal', () => {
  it('calcula aportes mensal, semanal e diário', () => {
    const plan = planGoal({ targetAmount: 5000, savedAmount: 500, targetDate: '2027-07-31' }, TODAY);
    expect(plan.remaining).toBe(4500);
    expect(plan.days).toBe(246);
    expect(plan.perMonth).toBeCloseTo(556.86, 1);
    expect(plan.perDay).toBeCloseTo(18.3, 1);
    expect(plan.progress).toBeCloseTo(0.1);
  });

  it('marca meta concluída', () => {
    expect(planGoal({ targetAmount: 100, savedAmount: 120, targetDate: '2027-01-01' }, TODAY).done).toBe(true);
  });
});

describe('projectCompletion', () => {
  it('projeta a data com base na economia mensal', () => {
    expect(projectCompletion(1000, 250, TODAY)).toEqual({ months: 4, date: '2027-03-27' });
    expect(projectCompletion(1000, 0, TODAY)).toBeNull();
  });
});

describe('parseGoalText', () => {
  it('extrai nome, valor e data da frase', () => {
    expect(parseGoalText('Quero comprar um notebook de 5 mil até julho', TODAY)).toEqual({
      name: 'Notebook',
      targetAmount: 5000,
      targetDate: '2027-07-31',
    });
  });

  it('aceita ano explícito e valores com centavos', () => {
    expect(parseGoalText('juntar para viagem por 8.000,00 até dezembro de 2027', TODAY)).toEqual({
      name: 'Viagem',
      targetAmount: 8000,
      targetDate: '2027-12-31',
    });
  });
});

describe('insights', () => {
  const list = [
    tx({ type: 'entrada', amount: 4000, categoryId: 'salario' }),
    tx({ amount: 900, categoryId: 'mercado' }),
    tx({ amount: 300, categoryId: 'lazer' }),
    tx({ amount: 400, categoryId: 'mercado', date: '2026-10-05' }),
  ];

  it('agrupa gastos por categoria em ordem decrescente', () => {
    expect(spendingByCategory(list, '2026-11').map((s) => [s.categoryId, s.value])).toEqual([
      ['mercado', 900],
      ['lazer', 300],
    ]);
  });

  it('gera série mensal', () => {
    const series = monthlySeries(list, '2026-11', 2);
    expect(series.map((s) => [s.month, s.expense])).toEqual([
      ['2026-10', 400],
      ['2026-11', 1200],
    ]);
  });

  it('gera frases de resumo', () => {
    const insights = monthlyInsights(list, '2026-11');
    expect(insights[0]).toContain('70%');
    expect(insights.some((i) => i.startsWith('Mercado é sua maior categoria'))).toBe(true);
    expect(insights.some((i) => i.startsWith('Mercado subiu 125%'))).toBe(true);
  });
});
