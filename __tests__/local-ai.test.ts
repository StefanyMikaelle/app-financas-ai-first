import { describe, expect, it } from '@jest/globals';

import { parseShoppingListText, parseSpokenTransaction } from '@/lib/ai/local';
import { receiptSchema, spokenTransactionSchema } from '@/lib/ai/schemas';

const TODAY = '2026-11-27';

describe('parseSpokenTransaction', () => {
  it('entende gasto com valor, local e "ontem"', () => {
    const t = parseSpokenTransaction('Gastei 45 reais no Uber ontem', TODAY);
    expect(t).toMatchObject({ type: 'saida', amount: 45, date: '2026-11-26', description: 'Uber', categoryId: 'transporte' });
  });

  it('entende entrada e centavos', () => {
    const t = parseSpokenTransaction('recebi 3.500,50 de salário', TODAY);
    expect(t).toMatchObject({ type: 'entrada', amount: 3500.5, categoryId: 'salario' });
  });

  it('entende parcelas e "mil"', () => {
    const t = parseSpokenTransaction('comprei uma TV de 2 mil em 10x na Magalu', TODAY);
    expect(t.amount).toBe(2000);
    expect(t.installments).toBe(10);
    expect(t.categoryId).toBe('compras');
  });

  it('usa o mês anterior quando o dia ainda não chegou', () => {
    expect(parseSpokenTransaction('paguei 100 no mercado dia 30', TODAY).date).toBe('2026-10-30');
    expect(parseSpokenTransaction('paguei 100 no mercado dia 5', TODAY).date).toBe('2026-11-05');
  });

  it('gera saída válida para o schema', () => {
    expect(() => spokenTransactionSchema.parse(parseSpokenTransaction('gastei 20 na padaria', TODAY))).not.toThrow();
  });
});

describe('parseShoppingListText', () => {
  it('separa itens, quantidades e unidades', () => {
    const { items } = parseShoppingListText('arroz, 2 litros de leite, café e sabão em pó');
    expect(items).toEqual([
      { name: 'Arroz', quantity: 1, unit: undefined },
      { name: 'Leite', quantity: 2, unit: 'L' },
      { name: 'Café', quantity: 1, unit: undefined },
      { name: 'Sabão em pó', quantity: 1, unit: undefined },
    ]);
  });

  it('aceita lista em linhas com marcadores e números por extenso', () => {
    const { items } = parseShoppingListText('- 1kg de feijão\n• duas caixas de leite\n3) ovos');
    expect(items).toEqual([
      { name: 'Feijão', quantity: 1, unit: 'kg' },
      { name: 'Leite', quantity: 2, unit: 'cx' },
      { name: 'Ovos', quantity: 1, unit: undefined },
    ]);
  });
});

describe('receiptSchema', () => {
  it('corrige categoria desconhecida e rejeita data inválida', () => {
    const base = { kind: 'receipt', merchant: 'X', date: TODAY, total: '10.5', categoryId: 'foo', items: [], confidence: 2 };
    const parsed = receiptSchema.parse(base);
    expect(parsed.categoryId).toBe('outros');
    expect(parsed.total).toBe(10.5);
    expect(parsed.confidence).toBe(0.5);
    expect(() => receiptSchema.parse({ ...base, date: '27/11/2026' })).toThrow();
  });
});
