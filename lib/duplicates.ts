import { Transaction } from './types';

function normalize(text = '') {
  return text.toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/[^a-z0-9]/g, '');
}

export function findDuplicate(
  transactions: Transaction[],
  candidate: { amount: number; date: string; description: string; merchant?: string },
) {
  const name = normalize(candidate.merchant || candidate.description);
  return transactions.find((t) => {
    if (Math.abs(t.amount - candidate.amount) > 0.01) return false;
    const days = Math.abs(new Date(t.date).getTime() - new Date(candidate.date).getTime()) / 86_400_000;
    if (days > 3) return false;
    const other = normalize(t.merchant || t.description);
    return !name || !other || other.includes(name.slice(0, 6)) || name.includes(other.slice(0, 6));
  });
}
