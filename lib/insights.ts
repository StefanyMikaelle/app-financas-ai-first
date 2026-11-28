import { CATEGORY_MAP } from './categories';
import { formatBRL, monthKey, toISODate } from './format';
import { summarize } from './transactions';
import { CategoryId, Transaction } from './types';

export interface CategorySlice {
  categoryId: CategoryId;
  label: string;
  color: string;
  value: number;
}

export function spendingByCategory(transactions: Transaction[], month: string): CategorySlice[] {
  const totals = new Map<CategoryId, number>();
  for (const t of transactions) {
    if (t.type !== 'saida' || !t.date.startsWith(month)) continue;
    totals.set(t.categoryId, (totals.get(t.categoryId) ?? 0) + t.amount);
  }
  return [...totals.entries()]
    .map(([categoryId, value]) => ({
      categoryId,
      label: CATEGORY_MAP[categoryId].label,
      color: CATEGORY_MAP[categoryId].color,
      value: Math.round(value * 100) / 100,
    }))
    .sort((a, b) => b.value - a.value);
}

export function lastMonths(reference: string, count: number) {
  const [y, m] = reference.split('-').map(Number);
  return Array.from({ length: count }, (_, i) => monthKey(toISODate(new Date(y, m - 1 - (count - 1 - i), 1))));
}

export function monthlySeries(transactions: Transaction[], reference: string, count = 6) {
  return lastMonths(reference, count).map((month) => ({ month, ...summarize(transactions, month) }));
}

export function averageMonthlyByCategory(transactions: Transaction[], reference: string, months = 3) {
  const keys = lastMonths(reference, months);
  const result = new Map<CategoryId, number>();
  for (const key of keys) {
    for (const slice of spendingByCategory(transactions, key)) {
      result.set(slice.categoryId, (result.get(slice.categoryId) ?? 0) + slice.value / months);
    }
  }
  return result;
}

export function monthlyInsights(transactions: Transaction[], month: string): string[] {
  const current = summarize(transactions, month);
  const [previousMonth] = lastMonths(month, 2);
  const previous = summarize(transactions, previousMonth);
  const slices = spendingByCategory(transactions, month);
  const previousSlices = new Map(spendingByCategory(transactions, previousMonth).map((s) => [s.categoryId, s.value]));
  const insights: string[] = [];

  if (current.income === 0 && current.expense === 0) {
    return ['Ainda não há lançamentos neste mês. Fotografe um recibo ou dite um gasto para começar.'];
  }

  if (current.income > 0) {
    const rate = current.balance / current.income;
    insights.push(
      rate >= 0
        ? `Você guardou ${Math.round(rate * 100)}% do que entrou este mês (${formatBRL(current.balance)}).`
        : `Seus gastos passaram as entradas em ${formatBRL(-current.balance)}. Vale rever as maiores categorias.`,
    );
  }

  if (slices[0] && current.expense > 0) {
    const share = Math.round((slices[0].value / current.expense) * 100);
    insights.push(`${slices[0].label} é sua maior categoria: ${formatBRL(slices[0].value)} (${share}% dos gastos).`);
  }

  for (const slice of slices) {
    const before = previousSlices.get(slice.categoryId);
    if (before && before > 0 && slice.value > before * 1.2 && slice.value - before > 50) {
      insights.push(`${slice.label} subiu ${Math.round((slice.value / before - 1) * 100)}% em relação ao mês passado.`);
      break;
    }
  }

  if (previous.expense > 0 && current.expense < previous.expense) {
    insights.push(`Você gastou ${formatBRL(previous.expense - current.expense)} a menos que no mês passado.`);
  }

  const subscriptions = slices.find((s) => s.categoryId === 'assinaturas');
  if (subscriptions) {
    insights.push(`Assinaturas somam ${formatBRL(subscriptions.value)}/mês — revise as que você usa pouco.`);
  }

  return insights;
}
