import { router } from 'expo-router';
import { useMemo, useState } from 'react';
import { Text, View } from 'react-native';

import { DonutChart, IncomeExpenseBars } from '@/components/charts';
import { Icon } from '@/components/Icon';
import { Button, Card, Chip, EmptyState, Muted, ProgressBar, Row, Screen, Subtitle } from '@/components/ui';
import { palette } from '@/constants/Colors';
import { formatBRL, monthKey, monthLabel, todayISO } from '@/lib/format';
import { planGoal } from '@/lib/goals';
import { lastMonths, monthlyInsights, monthlySeries, spendingByCategory } from '@/lib/insights';
import { useStore } from '@/lib/store';
import { summarize } from '@/lib/transactions';

export default function HomeScreen() {
  const { state } = useStore();
  const currentMonth = monthKey(todayISO());
  const [month, setMonth] = useState(currentMonth);
  const months = lastMonths(currentMonth, 4).reverse();

  const totals = summarize(state.transactions, month);
  const today = todayISO();
  const allTime = summarize(state.transactions.filter((t) => t.date <= today));
  const slices = useMemo(() => spendingByCategory(state.transactions, month), [state.transactions, month]);
  const series = useMemo(() => monthlySeries(state.transactions, month), [state.transactions, month]);
  const insights = useMemo(() => monthlyInsights(state.transactions, month), [state.transactions, month]);

  return (
    <Screen>
      <Card style={{ backgroundColor: palette.primary, borderColor: palette.primary }}>
        <Text style={{ color: '#c7d2fe' }}>Saldo acumulado</Text>
        <Text style={{ color: '#fff', fontSize: 28, fontWeight: '800' }} testID="saldo-total">
          {formatBRL(allTime.balance)}
        </Text>
        <Row style={{ justifyContent: 'space-between' }}>
          <Text style={{ color: '#bbf7d0' }}>↑ {formatBRL(totals.income)} no mês</Text>
          <Text style={{ color: '#fecaca' }}>↓ {formatBRL(totals.expense)} no mês</Text>
        </Row>
      </Card>

      <Row>
        <Button label="Fotografar" icon={<Icon name="camera" color="#fff" />} style={{ flex: 1 }} onPress={() => router.push('/capturar')} />
        <Button
          label="Falar gasto"
          variant="secondary"
          icon={<Icon name="mic" color={palette.primary} />}
          style={{ flex: 1 }}
          onPress={() => router.push('/capturar')}
        />
      </Row>

      <Row style={{ flexWrap: 'wrap' }}>
        {months.map((m) => (
          <Chip key={m} label={monthLabel(m)} selected={m === month} onPress={() => setMonth(m)} />
        ))}
      </Row>

      <Card>
        <Row>
          <Icon name="sparkles" color={palette.primary} />
          <Subtitle>Resumo da IA</Subtitle>
        </Row>
        {insights.map((text) => (
          <Text key={text} style={{ color: palette.text, lineHeight: 20 }}>
            • {text}
          </Text>
        ))}
      </Card>

      <Card>
        <Subtitle>Gastos por categoria</Subtitle>
        {slices.length === 0 ? <Muted>Sem gastos em {monthLabel(month)}.</Muted> : <DonutChart data={slices} />}
      </Card>

      <Card>
        <Subtitle>Entradas × saídas (6 meses)</Subtitle>
        <IncomeExpenseBars data={series} />
      </Card>

      <Card>
        <Row style={{ justifyContent: 'space-between' }}>
          <Subtitle>Metas</Subtitle>
          <Button label="Ver todas" variant="ghost" onPress={() => router.push('/metas')} />
        </Row>
        {state.goals.length === 0 ? (
          <EmptyState title="Nenhuma meta" description="Crie uma meta para saber quanto economizar por mês." />
        ) : (
          state.goals.slice(0, 3).map((goal) => {
            const plan = planGoal(goal, todayISO());
            return (
              <View key={goal.id} style={{ gap: 4 }}>
                <Row style={{ justifyContent: 'space-between' }}>
                  <Text style={{ fontWeight: '600', color: palette.text }}>{goal.name}</Text>
                  <Muted>{Math.round(plan.progress * 100)}%</Muted>
                </Row>
                <ProgressBar value={plan.progress} />
                <Muted>Guarde {formatBRL(plan.perMonth)}/mês</Muted>
              </View>
            );
          })
        )}
      </Card>
    </Screen>
  );
}
