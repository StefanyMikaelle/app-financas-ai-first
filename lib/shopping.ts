import { ReceiptItem, ShoppingItem, Transaction } from './types';

export function normalizeName(text: string) {
  return text
    .toLowerCase()
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .replace(/\b\d+([.,]\d+)?\s*(kg|g|l|ml|un)\b/g, '')
    .replace(/[^a-z\s]/g, ' ')
    .replace(/\s+/g, ' ')
    .trim();
}

function firstWord(text: string) {
  return normalizeName(text).split(' ')[0] ?? '';
}

export function namesMatch(a: string, b: string) {
  const na = normalizeName(a);
  const nb = normalizeName(b);
  if (!na || !nb) return false;
  if (na.includes(nb) || nb.includes(na)) return true;
  const wa = firstWord(a);
  return wa.length >= 3 && wa === firstWord(b);
}

export function lastKnownPrice(name: string, transactions: Transaction[]): number | undefined {
  const sorted = [...transactions].sort((a, b) => b.date.localeCompare(a.date));
  for (const t of sorted) {
    const item = t.items?.find((i) => namesMatch(i.name, name));
    if (item) return item.unitPrice ?? item.total / (item.quantity || 1);
  }
  return undefined;
}

export function estimateItemPrice(item: Pick<ShoppingItem, 'name' | 'quantity'>, transactions: Transaction[]) {
  const unit = lastKnownPrice(item.name, transactions);
  return unit === undefined ? undefined : Math.round(unit * item.quantity * 100) / 100;
}

export function reconcileWithReceipt(list: ShoppingItem[], receiptItems: ReceiptItem[]): ShoppingItem[] {
  return list
    .filter((item) => !item.purchased)
    .flatMap((item) => {
      const match = receiptItems.find((r) => namesMatch(r.name, item.name));
      return match ? [{ ...item, purchased: true, paidPrice: match.total }] : [];
    });
}

export function listTotals(items: ShoppingItem[]) {
  let estimated = 0;
  let paid = 0;
  let unknown = 0;
  for (const item of items) {
    if (item.estimatedPrice !== undefined) estimated += item.estimatedPrice;
    else unknown += 1;
    if (item.paidPrice !== undefined) paid += item.paidPrice;
  }
  return { estimated, paid, unknown };
}
