import { router } from 'expo-router';
import { useMemo, useState } from 'react';
import { Alert, Platform, Text, View } from 'react-native';

import { Icon } from '@/components/Icon';
import { TransactionRow } from '@/components/TransactionRow';
import { Button, Card, Chip, EmptyState, Row, Screen, styles } from '@/components/ui';
import { palette } from '@/constants/Colors';
import { formatBRL, monthKey, monthLabel, todayISO } from '@/lib/format';
import { useStore } from '@/lib/store';
import { summarize } from '@/lib/transactions';
import { Transaction } from '@/lib/types';

type Filter = 'todos' | 'entrada' | 'saida';

function confirmDelete(message: string, onConfirm: () => void) {
  if (Platform.OS === 'web') {
    if (window.confirm(message)) onConfirm();
    return;
  }
  Alert.alert('Excluir', message, [
    { text: 'Cancelar', style: 'cancel' },
    { text: 'Excluir', style: 'destructive', onPress: onConfirm },
  ]);
}

export default function TransactionsScreen() {
  const { state, dispatch } = useStore();
  const [filter, setFilter] = useState<Filter>('todos');
  const [month, setMonth] = useState(monthKey(todayISO()));

  const months = useMemo(() => {
    const keys = new Set(state.transactions.map((t) => monthKey(t.date)));
    keys.add(monthKey(todayISO()));
    return [...keys].sort().reverse();
  }, [state.transactions]);

  const list = useMemo(
    () =>
      state.transactions
        .filter((t) => t.date.startsWith(month))
        .filter((t) => filter === 'todos' || t.type === filter)
        .sort((a, b) => b.date.localeCompare(a.date) || b.createdAt.localeCompare(a.createdAt)),
    [state.transactions, filter, month],
  );
  const totals = summarize(state.transactions, month);

  const remove = (t: Transaction) =>
    confirmDelete(`Excluir "${t.description}"?`, () => dispatch({ type: 'removeTransaction', id: t.id }));

  return (
    <Screen>
      <Row style={{ flexWrap: 'wrap' }}>
        {months.map((m) => (
          <Chip key={m} label={monthLabel(m)} selected={m === month} onPress={() => setMonth(m)} />
        ))}
      </Row>
      <Row>
        <Card style={{ flex: 1 }}>
          <Text style={styles.muted}>Entradas</Text>
          <Text style={{ fontSize: 18, fontWeight: '700', color: palette.income }}>{formatBRL(totals.income)}</Text>
        </Card>
        <Card style={{ flex: 1 }}>
          <Text style={styles.muted}>Saídas</Text>
          <Text style={{ fontSize: 18, fontWeight: '700', color: palette.expense }}>{formatBRL(totals.expense)}</Text>
        </Card>
      </Row>
      <Row>
        <Chip label="Todos" selected={filter === 'todos'} onPress={() => setFilter('todos')} />
        <Chip label="Entradas" selected={filter === 'entrada'} color={palette.income} onPress={() => setFilter('entrada')} />
        <Chip label="Saídas" selected={filter === 'saida'} color={palette.expense} onPress={() => setFilter('saida')} />
      </Row>
      <Button
        label="Lançamento manual"
        variant="secondary"
        icon={<Icon name="add" color={palette.primary} />}
        onPress={() => router.push('/novo')}
        testID="btn-novo-manual"
      />
      {list.length === 0 ? (
        <EmptyState title="Nenhum lançamento neste mês" description="Fotografe um recibo na aba Capturar ou adicione manualmente." />
      ) : (
        <Card>
          {list.map((t, i) => (
            <View key={t.id} style={i > 0 ? { borderTopWidth: 1, borderTopColor: palette.border } : undefined}>
              <TransactionRow transaction={t} onLongPress={() => remove(t)} />
            </View>
          ))}
          <Text style={[styles.muted, { textAlign: 'center' }]}>Pressione e segure um lançamento para excluir.</Text>
        </Card>
      )}
    </Screen>
  );
}
