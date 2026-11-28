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

  it('valor da parcela vira total e mil sozinho conta', () => {
    const tx = parseSpokenTransaction('Paguei 180 em 3x de 60 reais', today);
    expect(tx.amount).toBe(180);
    expect(parseSpokenTransaction('comprei uma tv em 10x de 150 reais', today).amount).toBe(1500);
    expect(parseSpokenTransaction('Paguei mil e quatrocentos de aluguel', today).amount).toBe(1400);
    expect(parseSpokenTransaction('comprei uma TV 4K em 10x de 180 reais', today).amount).toBe(1800);
    expect(parseSpokenTransaction('paguei em 3 vezes de 2 mil reais', today).amount).toBe(6000);
  });

  it('decimal com zero à esquerda não é milhar', () => {
    expect(parseAmount('0.500')).toBe(0.5);
  });

  it('meta: anos e aportes mensais não viram valor', () => {
    expect(parseGoalText('Quero comprar um notebook de 2000 em 6 meses', today).targetAmount).toBe(2000);
    expect(parseGoalText('Quero comprar um notebook de 3000 até julho de 2027', today).targetAmount).toBe(3000);
    expect(parseGoalText('notebook de 3000 poupando 500 reais por mês', today).targetAmount).toBe(3000);
    expect(parseGoalText('notebook de 1500 até julho/2027', today).targetAmount).toBe(1500);
    expect(parseGoalText('notebook até 2000 reais em 6 meses', today).targetAmount).toBe(2000);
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
    const h = '[número oculto]';
    expect(maskSensitive('cartão 378282246310005')).toBe(`cartão ${h}`);
    expect(maskSensitive('cartão 3782 822463 10005')).toBe(`cartão ${h}`);
    expect(maskSensitive('loja 12 12345678909')).toBe(`loja ${h}`);
    expect(maskSensitive('ref 123-4111 1111-1111 1111')).toBe(`ref ${h}`);
    expect(maskSensitive('4111 1111 1111 1111 e cpf 123.456.789-09')).toBe(`${h} e cpf ${h}`);
    expect(maskSensitive('cpf 123 456 789 09')).toBe(`cpf ${h}`);
    expect(maskSensitive('gastei 1.234,56 dia 27/11/2026')).toBe('gastei 1.234,56 dia 27/11/2026');
    expect(maskSensitive('gastei 150 27/11/2026')).toBe('gastei 150 27/11/2026');
    expect(maskSensitive('cpf 123\u00a0456\u00a0789\u00a009')).toBe(`cpf ${h}`);
  });
});
