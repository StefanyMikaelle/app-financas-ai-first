import { suggestCategory } from '../categorize';
import { parseAmount, toISODate } from '../format';
import {
  AiRequest,
  AiTask,
  AiTaskResult,
  InvoiceExtraction,
  ReceiptExtraction,
  ShoppingListExtraction,
  SpokenTransaction,
} from './schemas';

const NUMBER_WORDS: Record<string, number> = {
  um: 1, uma: 1, dois: 2, duas: 2, tres: 3, três: 3, quatro: 4, cinco: 5, seis: 6, sete: 7, oito: 8, nove: 9,
  dez: 10, onze: 11, doze: 12, quinze: 15, vinte: 20, trinta: 30, quarenta: 40, cinquenta: 50, sessenta: 60,
  setenta: 70, oitenta: 80, noventa: 90, cem: 100, cento: 100, duzentos: 200, trezentos: 300, quatrocentos: 400,
  quinhentos: 500, seiscentos: 600, setecentos: 700, oitocentos: 800, novecentos: 900,
};

function shiftDays(today: string, days: number) {
  const [y, m, d] = today.split('-').map(Number);
  return toISODate(new Date(y, m - 1, d + days));
}

function capitalize(text: string) {
  return text.charAt(0).toUpperCase() + text.slice(1);
}

const AMOUNT_PATTERN = /(r\$\s*)?(\d+(?:[.,]\d{3})*(?:[.,]\d{1,2})?)\s*(mil\b)?\s*(reais|real|conto|contos|pila)?/g;

const INSTALLMENT_PATTERN = /em\s+(\d{1,2})\s*(?:x|vezes|parcelas)(?:\s+de\s+(?:r\$\s*)?(\d+(?:[.,]\d{3})*(?:[.,]\d{1,2})?)\s*(mil\b)?\s*(?:reais|real)?)?/;

function extractAmount(text: string) {
  const installment = text.match(INSTALLMENT_PATTERN);
  const withoutDates = text
    .replace(new RegExp(INSTALLMENT_PATTERN.source, 'g'), ' ')
    .replace(/\bdia\s+\d{1,2}\b/g, ' ')
    .replace(/\b\d{1,2}\/\d{1,2}(?:\/\d{2,4})?\b/g, ' ');
  const matches = [...withoutDates.matchAll(AMOUNT_PATTERN)];
  const toValue = (m: RegExpMatchArray) => (parseAmount(m[2]) ?? 0) * (m[3] ? 1000 : 1);
  const marked = matches.find((m) => m[1] || m[3] || m[4]);
  if (marked) return toValue(marked);
  if (installment?.[2]) {
    const perInstallment = (parseAmount(installment[2]) ?? 0) * (installment[3] ? 1000 : 1);
    return Math.round(Number(installment[1]) * perInstallment * 100) / 100;
  }
  if (matches[0]) return toValue(matches[0]);
  return spelledAmount(withoutDates);
}

function spelledAmount(text: string) {
  let total = 0;
  let current = 0;
  let started = false;
  for (const word of text.split(/\s+/)) {
    if (NUMBER_WORDS[word] !== undefined) {
      current += NUMBER_WORDS[word];
      started = true;
    } else if (word === 'mil') {
      total += (current || 1) * 1000;
      current = 0;
      started = true;
    } else if (word === 'e' && started) {
      continue;
    } else if (started) {
      break;
    }
  }
  return total + current;
}

export function parseSpokenTransaction(input: string, today: string): SpokenTransaction {
  const text = input.toLowerCase().trim();
  const type = /\b(recebi|ganhei|entrou|caiu|salário|salario|me pagaram|vendi)\b/.test(text) ? 'entrada' : 'saida';

  const amount = extractAmount(text);

  let date = today;
  if (/\banteontem\b/.test(text)) date = shiftDays(today, -2);
  else if (/\bontem\b/.test(text)) date = shiftDays(today, -1);
  else {
    const day = text.match(/\bdia\s+(\d{1,2})\b/);
    if (day) {
      const [y, m] = today.split('-').map(Number);
      const dayNumber = Number(day[1]);
      const candidate = toISODate(new Date(y, m - 1, dayNumber));
      date = candidate > today ? toISODate(new Date(y, m - 2, dayNumber)) : candidate;
    }
  }

  const installmentsMatch = text.match(/em\s+(\d{1,2})\s*(?:x|vezes|parcelas)/);
  const installments = installmentsMatch ? Number(installmentsMatch[1]) : undefined;

  const cleaned = text
    .replace(/em\s+\d{1,2}\s*(?:x|vezes|parcelas)/g, ' ')
    .replace(/\b(anteontem|ontem|hoje|dia\s+\d{1,2})\b/g, ' ')
    .replace(/r?\$?\s*\d+(?:[.,]\d+)*\s*(mil)?\s*(reais|real|conto|contos|pila)?/g, ' ')
    .replace(/\s+/g, ' ')
    .trim();
  const subject = cleaned.match(/\b(?:no|na|nos|nas|em|com|de|do|da|pro|pra|para)\s+(.+)$/);
  const description = capitalize(
    (subject ? subject[1] : cleaned.replace(/\b(gastei|paguei|comprei|recebi|ganhei)\b/g, ''))
      .replace(/^(o|a|os|as|um|uma)\s+/, '')
      .trim() || (type === 'entrada' ? 'Entrada' : 'Gasto'),
  );

  return {
    type,
    amount,
    date,
    description,
    categoryId: suggestCategory(text, type),
    installments,
    confidence: amount > 0 ? 0.7 : 0.3,
  };
}

const UNIT_ALIASES: Record<string, string> = {
  kg: 'kg', kilo: 'kg', kilos: 'kg', quilo: 'kg', quilos: 'kg', g: 'g', gramas: 'g',
  l: 'L', litro: 'L', litros: 'L', ml: 'ml', un: 'un', unidade: 'un', unidades: 'un',
  pacote: 'pct', pacotes: 'pct', pct: 'pct', caixa: 'cx', caixas: 'cx', cx: 'cx',
  lata: 'lata', latas: 'lata', duzia: 'dz', dúzia: 'dz', duzias: 'dz', dúzias: 'dz', garrafa: 'garrafa', garrafas: 'garrafa',
};

export function parseShoppingListText(input: string): ShoppingListExtraction {
  const parts = input
    .replace(/^\s*(lista( de compras)?|comprar|preciso comprar)\s*:?/i, '')
    .split(/\n|,|;|\s+e\s+|\s+mais\s+/i)
    .map((p) => p.replace(/^\s*(?:[-*•]|\d+[.)])\s*/, '').trim())
    .filter(Boolean);

  const items = parts.map((part) => {
    const tokens = part.toLowerCase().split(/\s+/);
    let quantity = 1;
    let unit: string | undefined;
    const first = tokens[0];
    const numeric = first.match(/^(\d+(?:[.,]\d+)?)([a-z]+)?$/);
    if (numeric) {
      quantity = parseAmount(numeric[1]) ?? 1;
      tokens.shift();
      if (numeric[2] && UNIT_ALIASES[numeric[2]]) unit = UNIT_ALIASES[numeric[2]];
    } else if (NUMBER_WORDS[first] !== undefined) {
      quantity = NUMBER_WORDS[first];
      tokens.shift();
    }
    if (!unit && tokens[0] && UNIT_ALIASES[tokens[0]]) unit = UNIT_ALIASES[tokens.shift()!];
    if (tokens[0] === 'de') tokens.shift();
    const name = capitalize(tokens.join(' ').trim() || part);
    return { name, quantity, unit };
  });

  return { items };
}

const SAMPLE_RECEIPTS: Omit<ReceiptExtraction, 'date'>[] = [
  {
    kind: 'receipt', type: 'saida', merchant: 'Supermercado Bom Preço', description: 'Compras do mercado', total: 187.4,
    categoryId: 'mercado', paymentMethod: 'Cartão de débito', confidence: 0.55,
    items: [
      { name: 'Arroz 5kg', quantity: 1, unitPrice: 27.9, total: 27.9 },
      { name: 'Leite integral', quantity: 6, unitPrice: 5.49, total: 32.94 },
      { name: 'Café 500g', quantity: 2, unitPrice: 18.9, total: 37.8 },
      { name: 'Sabão em pó', quantity: 1, unitPrice: 24.9, total: 24.9 },
      { name: 'Frango kg', quantity: 2.5, unitPrice: 15.98, total: 39.95 },
      { name: 'Banana kg', quantity: 1.6, unitPrice: 6.5, total: 10.4 },
      { name: 'Pão de forma', quantity: 1, unitPrice: 13.51, total: 13.51 },
    ],
  },
  {
    kind: 'receipt', type: 'saida', merchant: 'Drogaria São Paulo', description: 'Farmácia', total: 64.8,
    categoryId: 'saude', paymentMethod: 'Pix', confidence: 0.55,
    items: [
      { name: 'Dipirona 500mg', quantity: 1, unitPrice: 12.9, total: 12.9 },
      { name: 'Protetor solar', quantity: 1, unitPrice: 51.9, total: 51.9 },
    ],
  },
  {
    kind: 'receipt', type: 'saida', merchant: 'Restaurante Sabor Caseiro', description: 'Almoço', total: 42.5,
    categoryId: 'alimentacao', paymentMethod: 'Cartão de crédito', confidence: 0.55,
    items: [
      { name: 'Prato executivo', quantity: 1, unitPrice: 34.5, total: 34.5 },
      { name: 'Suco natural', quantity: 1, unitPrice: 8, total: 8 },
    ],
  },
];

let sampleIndex = 0;

function sampleReceipt(today: string): ReceiptExtraction {
  const sample = SAMPLE_RECEIPTS[sampleIndex % SAMPLE_RECEIPTS.length];
  sampleIndex += 1;
  return { ...sample, date: today };
}

function sampleInvoice(today: string): InvoiceExtraction {
  const d = (offset: number) => shiftDays(today, offset);
  return {
    kind: 'invoice',
    issuer: 'Cartão Exemplo',
    dueDate: shiftDays(today, 10),
    confidence: 0.55,
    transactions: [
      { date: d(-20), description: 'NETFLIX.COM', amount: 39.9, categoryId: 'assinaturas' },
      { date: d(-15), description: 'UBER *TRIP', amount: 23.7, categoryId: 'transporte' },
      { date: d(-12), description: 'MAGALU PARC 03/10', amount: 149.9, categoryId: 'compras', installment: { current: 3, total: 10 } },
      { date: d(-8), description: 'IFOOD *RESTAURANTE', amount: 56.4, categoryId: 'alimentacao' },
      { date: d(-3), description: 'POSTO IPIRANGA', amount: 180, categoryId: 'transporte' },
    ],
  };
}

const SAMPLE_HANDWRITTEN_LIST = 'arroz, 2 litros de leite, café, 1 kg de feijão, sabão em pó, 12 ovos';

export function runLocal<T extends AiTask>(request: AiRequest & { task: T }): AiTaskResult[T] {
  const { task, text = '', today } = request;
  switch (task) {
    case 'receipt':
      return sampleReceipt(today) as AiTaskResult[T];
    case 'invoice':
      return sampleInvoice(today) as AiTaskResult[T];
    case 'spoken-transaction':
      return parseSpokenTransaction(text, today) as AiTaskResult[T];
    case 'shopping-list':
      return parseShoppingListText(text || SAMPLE_HANDWRITTEN_LIST) as AiTaskResult[T];
  }
  throw new Error(`Tarefa desconhecida: ${task}`);
}
