import { parseAmount, toISODate } from './format';
import { Goal } from './types';

const MONTHS: Record<string, number> = {
  janeiro: 1, fevereiro: 2, marco: 3, março: 3, abril: 4, maio: 5, junho: 6, julho: 7,
  agosto: 8, setembro: 9, outubro: 10, novembro: 11, dezembro: 12,
};

function daysBetween(from: string, to: string) {
  return Math.round((new Date(to).getTime() - new Date(from).getTime()) / 86_400_000);
}

export function planGoal(goal: Pick<Goal, 'targetAmount' | 'savedAmount' | 'targetDate'>, today: string) {
  const remaining = Math.max(0, goal.targetAmount - goal.savedAmount);
  const days = Math.max(1, daysBetween(today, goal.targetDate));
  const months = Math.max(1, days / 30.44);
  const weeks = Math.max(1, days / 7);
  const round = (v: number) => Math.ceil(v * 100) / 100;
  return {
    remaining,
    days,
    months: Math.ceil(months),
    perMonth: round(remaining / months),
    perWeek: round(remaining / weeks),
    perDay: round(remaining / days),
    progress: goal.targetAmount > 0 ? Math.min(1, goal.savedAmount / goal.targetAmount) : 0,
    done: remaining === 0,
    overdue: daysBetween(today, goal.targetDate) < 0 && remaining > 0,
  };
}

export function projectCompletion(remaining: number, monthlySaving: number, today: string) {
  if (monthlySaving <= 0) return null;
  const months = Math.ceil(remaining / monthlySaving);
  const [y, m, d] = today.split('-').map(Number);
  return { months, date: toISODate(new Date(y, m - 1 + months, d)) };
}

export function parseGoalText(input: string, today: string) {
  const text = input.toLowerCase();
  const monthNames = Object.keys(MONTHS).join('|');
  const amountText = text
    .replace(/em\s+\d{1,2}\s+mes\w*/g, ' ')
    .replace(new RegExp(`\\b(?:${monthNames}|até|ate|em)\\s*(?:\\/|\\s+de\\s+|\\s+)20\\d{2}\\b(?!\\s*(?:reais|mil|k)\\b)`, 'g'), ' ')
    .replace(/(?:r\$\s*)?\d+(?:[.,]\d+)*\s*(?:mil\b|k\b)?\s*(?:reais)?\s*(?:por|ao|\/)\s*(?:m[eê]s|semana|dia)/g, ' ');
  const candidates = [...amountText.matchAll(/(r\$\s*)?(\d+(?:[.,]\d{3})*(?:[.,]\d{1,2})?)\s*(mil\b|k\b)?\s*(reais)?/g)]
    .map((m) => ({ marked: Boolean(m[1] || m[3] || m[4]), value: (parseAmount(m[2]) ?? 0) * (m[3] ? 1000 : 1) }));
  const marked = candidates.find((c) => c.marked);
  const targetAmount = marked ? marked.value : Math.max(0, ...candidates.map((c) => c.value));

  const [y, m] = today.split('-').map(Number);
  let targetDate: string | undefined;
  const monthName = Object.keys(MONTHS).find((name) => new RegExp(`\\b${name}\\b`).test(text));
  const yearMatch = text.match(/\b(20\d{2})\b/);
  if (monthName) {
    const month = MONTHS[monthName];
    const year = yearMatch ? Number(yearMatch[1]) : month <= m ? y + 1 : y;
    targetDate = toISODate(new Date(year, month, 0));
  } else {
    const inMonths = text.match(/em\s+(\d{1,2})\s+mes/);
    if (inMonths) targetDate = toISODate(new Date(y, m - 1 + Number(inMonths[1]), new Date().getDate()));
  }

  const nameMatch = text.match(/(?:comprar|juntar para|guardar para|economizar para|meta de|meta:)\s+(?:um|uma|o|a)?\s*(.+?)(?=\s+(?:de|por|até|ate|em|no valor)\s+(?:r\$\s*)?\d|\s+(?:até|ate|em)\s|$)/);
  const raw = (nameMatch?.[1] ?? '').trim();
  const name = raw ? raw.charAt(0).toUpperCase() + raw.slice(1) : '';
  return { name, targetAmount, targetDate };
}
