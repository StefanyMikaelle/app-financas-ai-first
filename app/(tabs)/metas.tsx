import { useState } from 'react';
import { Text, View } from 'react-native';

import { Icon } from '@/components/Icon';
import { Button, Card, Chip, EmptyState, Field, Muted, ProgressBar, Row, Screen, Subtitle } from '@/components/ui';
import { palette } from '@/constants/Colors';
import { CATEGORY_MAP } from '@/lib/categories';
import { formatBRL, formatDate, monthKey, parseAmount, todayISO, uid } from '@/lib/format';
import { parseGoalText, planGoal, projectCompletion } from '@/lib/goals';
import { averageMonthlyByCategory } from '@/lib/insights';
import { useStore } from '@/lib/store';
import { CategoryId, Goal } from '@/lib/types';

const CUTS = [10, 20, 30, 50];

export default function GoalsScreen() {
  const { state, dispatch } = useStore();
  const today = todayISO();
  const [phrase, setPhrase] = useState('');
  const [name, setName] = useState('');
  const [amount, setAmount] = useState('');
  const [date, setDate] = useState('');
  const [error, setError] = useState<string | null>(null);

  const fillFromPhrase = () => {
    const parsed = parseGoalText(phrase, today);
    if (parsed.name) setName(parsed.name);
    if (parsed.targetAmount) setAmount(String(parsed.targetAmount).replace('.', ','));
    if (parsed.targetDate) setDate(parsed.targetDate);
  };

  const create = () => {
    const targetAmount = parseAmount(amount);
    if (!name.trim()) return setError('Dê um nome para a meta.');
    if (!targetAmount || targetAmount <= 0) return setError('Informe o valor da meta.');
    if (!/^\d{4}-\d{2}-\d{2}$/.test(date) || date <= today) return setError('Informe uma data futura (AAAA-MM-DD).');
    setError(null);
    dispatch({
      type: 'addGoal',
      goal: { id: uid(), name: name.trim(), targetAmount, savedAmount: 0, targetDate: date, createdAt: new Date().toISOString() },
    });
    setPhrase('');
    setName('');
    setAmount('');
    setDate('');
  };

  return (
    <Screen>
      <Card>
        <Row>
          <Icon name="sparkles" color={palette.primary} />
          <Subtitle>Nova meta</Subtitle>
        </Row>
        <Field
          label="Descreva o que quer comprar"
          value={phrase}
          onChangeText={setPhrase}
          onSubmitEditing={fillFromPhrase}
          placeholder="Quero comprar um notebook de 5 mil até julho"
          testID="input-meta-frase"
        />
        <Button label="Preencher com IA" variant="secondary" onPress={fillFromPhrase} disabled={!phrase.trim()} />
        <Field label="Nome" value={name} onChangeText={setName} placeholder="Notebook" testID="input-meta-nome" />
        <Row>
          <View style={{ flex: 1 }}>
            <Field label="Valor (R$)" value={amount} onChangeText={setAmount} keyboardType="decimal-pad" testID="input-meta-valor" />
          </View>
          <View style={{ flex: 1 }}>
            <Field label="Até (AAAA-MM-DD)" value={date} onChangeText={setDate} testID="input-meta-data" />
          </View>
        </Row>
        {error && <Text style={{ color: palette.expense }}>{error}</Text>}
        <Button label="Criar meta" onPress={create} testID="btn-criar-meta" />
      </Card>

      {state.goals.length === 0 ? (
        <EmptyState title="Nenhuma meta ainda" description="Crie uma meta e o Fina calcula quanto economizar por mês, semana e dia." />
      ) : (
        state.goals.map((goal) => <GoalCard key={goal.id} goal={goal} />)
      )}
    </Screen>
  );
}

function GoalCard({ goal }: { goal: Goal }) {
  const { state, dispatch } = useStore();
  const today = todayISO();
  const plan = planGoal(goal, today);
  const [deposit, setDeposit] = useState('');
  const [cutCategory, setCutCategory] = useState<CategoryId | null>(null);
  const [cutPct, setCutPct] = useState(20);

  const averages = averageMonthlyByCategory(state.transactions, monthKey(today));
  const topCategories = [...averages.entries()].sort((a, b) => b[1] - a[1]).slice(0, 5);
  const selected = cutCategory ?? topCategories[0]?.[0] ?? null;
  const monthlyCut = selected ? (averages.get(selected) ?? 0) * (cutPct / 100) : 0;
  const withCut = projectCompletion(plan.remaining, plan.perMonth + monthlyCut, today);
  const onlyCut = projectCompletion(plan.remaining, monthlyCut, today);

  const addDeposit = () => {
    const value = parseAmount(deposit);
    if (!value) return;
    dispatch({ type: 'updateGoal', goal: { ...goal, savedAmount: Math.round((goal.savedAmount + value) * 100) / 100 } });
    setDeposit('');
  };

  return (
    <Card>
      <Row style={{ justifyContent: 'space-between' }}>
        <Subtitle>{goal.name}</Subtitle>
        <Button label="Excluir" variant="ghost" onPress={() => dispatch({ type: 'removeGoal', id: goal.id })} />
      </Row>
      <Muted>
        {formatBRL(goal.savedAmount)} de {formatBRL(goal.targetAmount)} · até {formatDate(goal.targetDate)}
      </Muted>
      <ProgressBar value={plan.progress} color={plan.done ? palette.income : palette.primary} />
      {plan.done ? (
        <Text style={{ color: palette.income, fontWeight: '700' }}>Meta concluída! 🎉</Text>
      ) : (
        <>
          {plan.overdue && <Text style={{ color: palette.expense }}>A data passou. Ajuste a meta ou continue guardando.</Text>}
          <Row style={{ justifyContent: 'space-between' }}>
            <Stat label="por mês" value={formatBRL(plan.perMonth)} />
            <Stat label="por semana" value={formatBRL(plan.perWeek)} />
            <Stat label="por dia" value={formatBRL(plan.perDay)} />
          </Row>
          <Muted>
            Faltam {formatBRL(plan.remaining)} em {plan.days} dias.
          </Muted>
        </>
      )}
      <Row>
        <View style={{ flex: 1 }}>
          <Field label="Guardei (R$)" value={deposit} onChangeText={setDeposit} keyboardType="decimal-pad" />
        </View>
        <Button label="Adicionar" onPress={addDeposit} style={{ alignSelf: 'flex-end' }} />
      </Row>

      {!plan.done && topCategories.length > 0 && (
        <View style={{ gap: 8, marginTop: 8, padding: 12, borderRadius: 12, backgroundColor: palette.primarySoft }}>
          <Text style={{ fontWeight: '600', color: palette.text }}>Simulador: e se eu cortar gastos?</Text>
          <Row style={{ flexWrap: 'wrap' }}>
            {topCategories.map(([id]) => (
              <Chip key={id} label={CATEGORY_MAP[id].label} color={CATEGORY_MAP[id].color} selected={selected === id} onPress={() => setCutCategory(id)} />
            ))}
          </Row>
          <Row>
            {CUTS.map((pct) => (
              <Chip key={pct} label={`-${pct}%`} selected={cutPct === pct} onPress={() => setCutPct(pct)} />
            ))}
          </Row>
          <Text style={{ color: palette.text }}>
            Cortando {cutPct}% de {selected ? CATEGORY_MAP[selected].label : ''} você economiza {formatBRL(monthlyCut)}/mês.
          </Text>
          {onlyCut && (
            <Muted>
              Só com esse corte, a meta sai em {onlyCut.months} {onlyCut.months === 1 ? 'mês' : 'meses'} ({formatDate(onlyCut.date)}).
            </Muted>
          )}
          {withCut && (
            <Muted>
              Somando ao plano de {formatBRL(plan.perMonth)}/mês, você chega lá em {formatDate(withCut.date)}.
            </Muted>
          )}
        </View>
      )}
    </Card>
  );
}

function Stat({ label, value }: { label: string; value: string }) {
  return (
    <View style={{ flex: 1, alignItems: 'center' }}>
      <Text style={{ fontWeight: '700', fontSize: 16, color: palette.text }}>{value}</Text>
      <Muted>{label}</Muted>
    </View>
  );
}
