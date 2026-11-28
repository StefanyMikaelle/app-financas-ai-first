import { useState } from 'react';
import { Text, View } from 'react-native';

import { Button, Chip, Field, Row, styles } from '@/components/ui';
import { palette } from '@/constants/Colors';
import { categoriesFor } from '@/lib/categories';
import { formatBRL, parseAmount, todayISO } from '@/lib/format';
import { CategoryId, TransactionType } from '@/lib/types';

export interface TransactionDraft {
  type: TransactionType;
  amount: number;
  date: string;
  description: string;
  merchant?: string;
  categoryId: CategoryId;
  installments?: number;
}

export function TransactionForm({
  initial,
  submitLabel = 'Salvar',
  onSubmit,
  onCancel,
}: {
  initial?: Partial<TransactionDraft>;
  submitLabel?: string;
  onSubmit: (draft: TransactionDraft) => void;
  onCancel?: () => void;
}) {
  const [type, setType] = useState<TransactionType>(initial?.type ?? 'saida');
  const [amount, setAmount] = useState(initial?.amount ? String(initial.amount).replace('.', ',') : '');
  const [date, setDate] = useState(initial?.date ?? todayISO());
  const [description, setDescription] = useState(initial?.description ?? '');
  const [categoryId, setCategoryId] = useState<CategoryId>(initial?.categoryId ?? 'outros');
  const [installments, setInstallments] = useState(initial?.installments ? String(initial.installments) : '1');
  const [error, setError] = useState<string | null>(null);

  const changeType = (t: TransactionType) => {
    setType(t);
    setCategoryId(t === 'entrada' ? 'outras_entradas' : 'outros');
  };

  const submit = () => {
    const value = parseAmount(amount);
    if (!value || value <= 0) return setError('Informe um valor maior que zero.');
    if (!/^\d{4}-\d{2}-\d{2}$/.test(date)) return setError('Data no formato AAAA-MM-DD.');
    if (!description.trim()) return setError('Informe uma descrição.');
    setError(null);
    onSubmit({
      type,
      amount: value,
      date,
      description: description.trim(),
      merchant: initial?.merchant,
      categoryId,
      installments: Math.max(1, Number(installments) || 1),
    });
  };

  const total = parseAmount(amount) ?? 0;
  const parcelas = Math.max(1, Number(installments) || 1);

  return (
    <View style={{ gap: 12 }}>
      <Row>
        <Chip label="Saída" selected={type === 'saida'} color={palette.expense} onPress={() => changeType('saida')} />
        <Chip label="Entrada" selected={type === 'entrada'} color={palette.income} onPress={() => changeType('entrada')} />
      </Row>
      <Field label="Valor (R$)" value={amount} onChangeText={setAmount} keyboardType="decimal-pad" placeholder="0,00" testID="input-valor" />
      <Field label="Descrição" value={description} onChangeText={setDescription} placeholder="Ex.: Mercado do mês" testID="input-descricao" />
      <Field label="Data (AAAA-MM-DD)" value={date} onChangeText={setDate} placeholder="2026-11-27" testID="input-data" />
      {type === 'saida' && (
        <Field label="Parcelas" value={installments} onChangeText={setInstallments} keyboardType="number-pad" testID="input-parcelas" />
      )}
      {type === 'saida' && parcelas > 1 && total > 0 && (
        <Text style={styles.muted}>
          {parcelas}x de {formatBRL(total / parcelas)} — as parcelas futuras serão lançadas automaticamente.
        </Text>
      )}
      <Text style={styles.label}>Categoria</Text>
      <View style={{ flexDirection: 'row', flexWrap: 'wrap', gap: 8 }}>
        {categoriesFor(type).map((c) => (
          <Chip key={c.id} label={c.label} color={c.color} selected={categoryId === c.id} onPress={() => setCategoryId(c.id)} />
        ))}
      </View>
      {error && <Text style={{ color: palette.expense }}>{error}</Text>}
      <Row>
        {onCancel && <Button label="Cancelar" variant="secondary" onPress={onCancel} style={{ flex: 1 }} />}
        <Button label={submitLabel} onPress={submit} style={{ flex: 1 }} testID="btn-salvar" />
      </Row>
    </View>
  );
}
