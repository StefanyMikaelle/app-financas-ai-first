import { describe, expect, it } from '@jest/globals';

import { parseSpokenTransaction } from '@/lib/ai/local';
import { parseAmount } from '@/lib/format';
import { parseGoalText } from '@/lib/goals';
import { maskSensitive } from '@/lib/privacy';
import { buildTransactions } from '@/lib/transactions';

const today = '2026-11-27';

describe('correções da revisão', () => {
  it('lê separador de milhar em BRL', () => {
    expect(parseAmount('1.500')).toBe(1500);
    expect(parseAmount('1.234.567')).toBe(1234567);
    expect(parseAmount('1.500,90')).toBe(1500.9);
    expect(parseAmount('45.90')).toBe(45.9);
  });

  it('entende valores por extenso com mil', () => {
    expect(parseSpokenTransaction('Recebi três mil de salário', today).amount).toBe(3000);
    expect(parseSpokenTransaction('gastei dois mil e quinhentos no aluguel', today).amount).toBe(2500);
  });

  it('não confunde o dia com o valor', () => {
    const tx = parseSpokenTransaction('Dia 15 gastei 45 reais no Uber', today);
    expect(tx.amount).toBe(45);
    expect(tx.date).toBe('2026-11-15');
  });

  it('não usa número de modelo como valor da meta', () => {
    expect(parseGoalText('Quero comprar um iPhone 15 de 5000 até julho', today).targetAmount).toBe(5000);
    expect(parseGoalText('Quero comprar um iPhone 15 de 5 mil', today).targetAmount).toBe(5000);
  });

  it('parcelas somam exatamente o total', () => {
    const list = buildTransactions(
      { type: 'saida', amount: 100, date: today, description: 'Compra', categoryId: 'compras', installments: 3 },
      { source: 'manual' },
    );
    expect(list.map((t) => t.amount)).toEqual([33.34, 33.33, 33.33]);
    expect(list.reduce((s, t) => s + Math.round(t.amount * 100), 0)).toBe(10000);
  });

  it('não persiste URLs blob temporárias', () => {
    const [tx] = buildTransactions(
      { type: 'saida', amount: 10, date: today, description: 'Café', categoryId: 'alimentacao' },
      { source: 'foto', imageUri: 'blob:http://localhost/abc' },
    );
    expect(tx.imageUri).toBeUndefined();
  });

  it('mascara cartão de 15 dígitos e CPF com espaços', () => {
    expect(maskSensitive('cartão 3782 822463 10005')).toBe('cartão **** **** **** 0005');
    expect(maskSensitive('cpf 123 456 789 09')).toBe('cpf ***.***.***-**');
  });
});
