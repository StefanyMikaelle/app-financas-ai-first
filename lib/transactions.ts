import type { TransactionDraft } from '@/components/TransactionForm';

import { toISODate, uid } from './format';
import { ReceiptItem, Transaction, TransactionSource } from './types';

function addMonths(iso: string, months: number) {
  const [y, m, d] = iso.split('-').map(Number);
  const date = new Date(y, m - 1 + months, 1);
  const lastDay = new Date(date.getFullYear(), date.getMonth() + 1, 0).getDate();
  date.setDate(Math.min(d, lastDay));
  return toISODate(date);
}

export function buildTransactions(
  draft: TransactionDraft,
  extra: { source: TransactionSource; imageUri?: string; items?: ReceiptItem[]; aiConfidence?: number; installmentStart?: number },
): Transaction[] {
  const createdAt = new Date().toISOString();
  const total = Math.max(1, draft.installments ?? 1);
  const base = {
    type: draft.type,
    description: draft.description,
    merchant: draft.merchant,
    categoryId: draft.categoryId,
    source: extra.source,
    imageUri: extra.imageUri?.startsWith('blob:') ? undefined : extra.imageUri,
    items: extra.items,
    aiConfidence: extra.aiConfidence,
    createdAt,
  };

  if (total === 1 || draft.type === 'entrada') {
    return [{ ...base, id: uid(), amount: round(draft.amount), date: draft.date }];
  }

  const start = Math.min(Math.max(1, extra.installmentStart ?? 1), total);
  const groupId = uid();
  const cents = Math.round(draft.amount * 100);
  const baseCents = Math.floor(cents / total);
  const remainder = cents - baseCents * total;
  return Array.from({ length: total - start + 1 }, (_, i) => ({
    ...base,
    id: uid(),
    amount: (baseCents + (start + i <= remainder ? 1 : 0)) / 100,
    date: addMonths(draft.date, i),
    installment: { current: start + i, total, groupId },
  }));
}

function round(value: number) {
  return Math.round(value * 100) / 100;
}

export function summarize(transactions: Transaction[], month?: string) {
  const list = month ? transactions.filter((t) => t.date.startsWith(month)) : transactions;
  let income = 0;
  let expense = 0;
  for (const t of list) {
    if (t.type === 'entrada') income += t.amount;
    else expense += t.amount;
  }
  return { income, expense, balance: income - expense };
}
