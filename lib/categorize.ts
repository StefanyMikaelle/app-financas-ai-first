import { CATEGORIES } from './categories';
import { CategoryId, CategoryRule, TransactionType } from './types';

function normalize(text: string) {
  return ` ${text.toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g, '')} `;
}

export function suggestCategory(
  text: string,
  type: TransactionType,
  rules: CategoryRule[] = [],
): CategoryId {
  const haystack = normalize(text);
  const rule = rules.find((r) => haystack.includes(normalize(r.pattern).trim()));
  if (rule) return rule.categoryId;

  for (const category of CATEGORIES) {
    if (category.type !== type) continue;
    if (category.keywords.some((k) => haystack.includes(normalize(k).trimEnd().replace(/^ /, '')))) {
      return category.id;
    }
  }
  return type === 'entrada' ? 'outras_entradas' : 'outros';
}
