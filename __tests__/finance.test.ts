import { describe, expect, it } from '@jest/globals';

import { suggestCategory } from '@/lib/categorize';
import { findDuplicate } from '@/lib/duplicates';
import { maskSensitive } from '@/lib/privacy';
import { estimateItemPrice, reconcileWithReceipt } from '@/lib/shopping';
import { buildTransactions, summarize } from '@/lib/transactions';
import { ShoppingItem, Transaction } from '@/lib/types';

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

describe('buildTransactions', () => {
  it('gera parcelas mensais a partir da parcela atual', () => {
    const list = buildTransactions(
      { type: 'saida', amount: 1000, date: '2026-01-31', description: 'TV', categoryId: 'compras', installments: 10 },
      { source: 'foto', installmentStart: 8 },
    );
    expect(list.map((t) => t.date)).toEqual(['2026-01-31', '2026-02-28', '2026-03-31']);
    expect(list.map((t) => t.installment?.current)).toEqual([8, 9, 10]);
    expect(list.every((t) => t.amount === 100)).toBe(true);
  });

  it('não parcela entradas', () => {
    const list = buildTransactions(
      { type: 'entrada', amount: 500, date: '2026-11-01', description: 'Freela', categoryId: 'outras_entradas', installments: 3 },
      { source: 'voz' },
    );
    expect(list).toHaveLength(1);
  });
});

describe('summarize', () => {
  it('soma entradas e saídas do mês', () => {
    const list = [tx({ type: 'entrada', amount: 3000 }), tx({ amount: 200 }), tx({ amount: 50, date: '2026-10-01' })];
    expect(summarize(list, '2026-11')).toEqual({ income: 3000, expense: 200, balance: 2800 });
  });
});

describe('suggestCategory', () => {
  it('usa regras aprendidas antes das palavras-chave', () => {
    expect(suggestCategory('UBER *TRIP', 'saida')).toBe('transporte');
    expect(suggestCategory('Padaria Pão Quente', 'saida', [{ pattern: 'pão quente', categoryId: 'mercado' }])).toBe('mercado');
  });
});

describe('findDuplicate', () => {
  it('detecta mesmo valor e estabelecimento em datas próximas', () => {
    const existing = [tx({ amount: 187.4, description: 'Compras', merchant: 'Supermercado Bom Preço' })];
    expect(findDuplicate(existing, { amount: 187.4, date: '2026-11-11', description: 'x', merchant: 'Supermercado Bom Preço' })).toBeDefined();
    expect(findDuplicate(existing, { amount: 187.4, date: '2026-11-20', description: 'x', merchant: 'Supermercado Bom Preço' })).toBeUndefined();
  });
});

describe('lista de compras', () => {
  const history = [
    tx({ items: [{ name: 'Leite integral', quantity: 6, unitPrice: 5.49, total: 32.94 }, { name: 'Café 500g', quantity: 1, total: 18.9 }] }),
  ];

  it('estima preço pelo histórico de recibos', () => {
    expect(estimateItemPrice({ name: 'Leite', quantity: 2 }, history)).toBe(10.98);
    expect(estimateItemPrice({ name: 'Picanha', quantity: 1 }, history)).toBeUndefined();
  });

  it('marca itens comprados ao conciliar com recibo', () => {
    const list: ShoppingItem[] = [
      { id: '1', name: 'Café', quantity: 1, purchased: false },
      { id: '2', name: 'Arroz', quantity: 1, purchased: false },
    ];
    const updated = reconcileWithReceipt(list, history[0].items!);
    expect(updated).toEqual([{ id: '1', name: 'Café', quantity: 1, purchased: true, paidPrice: 18.9 }]);
  });
});

describe('maskSensitive', () => {
  it('mascara cartão e CPF', () => {
    expect(maskSensitive('cartão 4111 1111 1111 1234 cpf 123.456.789-09')).toBe('cartão **** **** **** 1234 cpf ***.***.***-**');
  });
});
