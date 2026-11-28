import { router } from 'expo-router';
import { useMemo, useState } from 'react';
import { Image, Pressable, Text, View } from 'react-native';

import { AiBadge } from '@/components/AiBadge';
import { Icon } from '@/components/Icon';
import { TransactionForm } from '@/components/TransactionForm';
import { Button, Card, Chip, EmptyState, Muted, Row, Screen, Subtitle } from '@/components/ui';
import { palette } from '@/constants/Colors';
import { InvoiceExtraction, ReceiptExtraction } from '@/lib/ai/schemas';
import { categoriesFor } from '@/lib/categories';
import { suggestCategory } from '@/lib/categorize';
import { findDuplicate } from '@/lib/duplicates';
import { formatBRL, formatDate } from '@/lib/format';
import { clearPendingCapture, getPendingCapture, PendingCapture } from '@/lib/pending';
import { reconcileWithReceipt } from '@/lib/shopping';
import { useStore } from '@/lib/store';
import { buildTransactions } from '@/lib/transactions';
import { CategoryId } from '@/lib/types';

export default function ConfirmScreen() {
  const [capture] = useState(getPendingCapture);

  if (!capture) {
    return (
      <Screen>
        <EmptyState title="Nada para confirmar" description="Volte à aba Capturar e envie uma foto." />
        <Button label="Ir para Capturar" onPress={() => router.replace('/capturar')} />
      </Screen>
    );
  }

  return (
    <Screen>
      <Row style={{ alignItems: 'flex-start' }}>
        {capture.imageUri && (
          <Image source={{ uri: capture.imageUri }} style={{ width: 72, height: 96, borderRadius: 8, backgroundColor: palette.border }} />
        )}
        <View style={{ flex: 1, gap: 6 }}>
          <Subtitle>{capture.extraction.kind === 'receipt' ? 'Confira o recibo' : 'Confira a fatura'}</Subtitle>
          <AiBadge mode={capture.mode} confidence={capture.extraction.confidence} />
        </View>
      </Row>
      {capture.extraction.kind === 'receipt' ? (
        <ReceiptConfirm capture={capture} extraction={capture.extraction} />
      ) : (
        <InvoiceConfirm capture={capture} extraction={capture.extraction} />
      )}
    </Screen>
  );
}

function finish() {
  clearPendingCapture();
  router.replace('/lancamentos');
}

function ReceiptConfirm({ capture, extraction }: { capture: PendingCapture; extraction: ReceiptExtraction }) {
  const { state, dispatch } = useStore();
  const merchant = extraction.merchant;
  const categoryId = useMemo(
    () => suggestCategory(`${merchant} ${extraction.description ?? ''}`, extraction.type, state.categoryRules),
    [merchant, extraction, state.categoryRules],
  );
  const initialCategory = categoryId === 'outros' || categoryId === 'outras_entradas' ? extraction.categoryId : categoryId;
  const duplicate = findDuplicate(state.transactions, {
    amount: extraction.total,
    date: extraction.date,
    description: extraction.description ?? merchant,
    merchant,
  });

  return (
    <>
      {duplicate && (
        <Card style={{ backgroundColor: palette.warningSoft, borderColor: palette.warningSoft }}>
          <Text style={{ color: palette.warning, fontWeight: '600' }}>
            Possível duplicidade: “{duplicate.description}” de {formatBRL(duplicate.amount)} em {formatDate(duplicate.date)} já existe.
          </Text>
        </Card>
      )}
      {extraction.items.length > 0 && (
        <Card>
          <Subtitle>Itens lidos ({extraction.items.length})</Subtitle>
          {extraction.items.map((item, i) => (
            <Row key={`${item.name}-${i}`} style={{ justifyContent: 'space-between' }}>
              <Text style={{ flex: 1, color: palette.text }}>
                {item.quantity !== 1 ? `${item.quantity}× ` : ''}
                {item.name}
              </Text>
              <Text style={{ color: palette.text }}>{formatBRL(item.total)}</Text>
            </Row>
          ))}
          {extraction.paymentMethod && <Muted>Pagamento: {extraction.paymentMethod}</Muted>}
        </Card>
      )}
      <Card>
        <TransactionForm
          initial={{
            type: extraction.type,
            amount: extraction.total,
            date: extraction.date,
            description: extraction.description || merchant,
            merchant,
            categoryId: initialCategory,
            installments: extraction.installments,
          }}
          submitLabel="Confirmar e salvar"
          onCancel={() => {
            clearPendingCapture();
            router.back();
          }}
          onSubmit={(draft) => {
            if (draft.categoryId !== initialCategory && merchant) {
              dispatch({ type: 'upsertRule', rule: { pattern: merchant, categoryId: draft.categoryId } });
            }
            dispatch({
              type: 'addTransactions',
              transactions: buildTransactions(draft, {
                source: capture.source,
                imageUri: capture.imageUri,
                items: extraction.items,
                aiConfidence: extraction.confidence,
              }),
            });
            if (extraction.items.length > 0) {
              const updated = reconcileWithReceipt(state.shoppingItems, extraction.items);
              if (updated.length > 0) dispatch({ type: 'updateShoppingItems', items: updated });
            }
            finish();
          }}
        />
      </Card>
    </>
  );
}

interface InvoiceRow {
  selected: boolean;
  categoryId: CategoryId;
  originalCategoryId: CategoryId;
}

function InvoiceConfirm({ capture, extraction }: { capture: PendingCapture; extraction: InvoiceExtraction }) {
  const { state, dispatch } = useStore();
  const [rows, setRows] = useState<InvoiceRow[]>(() =>
    extraction.transactions.map((line) => {
      const fromRules = suggestCategory(line.description, 'saida', state.categoryRules);
      const categoryId = fromRules === 'outros' ? line.categoryId : fromRules;
      const duplicate = findDuplicate(state.transactions, line);
      return { selected: !duplicate, categoryId, originalCategoryId: categoryId };
    }),
  );
  const [editing, setEditing] = useState<number | null>(null);

  const update = (index: number, patch: Partial<InvoiceRow>) =>
    setRows((prev) => prev.map((r, i) => (i === index ? { ...r, ...patch } : r)));

  const total = extraction.transactions.reduce((sum, t, i) => (rows[i].selected ? sum + t.amount : sum), 0);

  const save = () => {
    const transactions = extraction.transactions.flatMap((line, i) => {
      const row = rows[i];
      if (!row.selected) return [];
      if (row.categoryId !== row.originalCategoryId) {
        dispatch({ type: 'upsertRule', rule: { pattern: line.description.replace(/\s*parc.*$/i, ''), categoryId: row.categoryId } });
      }
      return buildTransactions(
        {
          type: 'saida',
          amount: line.installment ? line.amount * line.installment.total : line.amount,
          date: line.date,
          description: line.description,
          merchant: line.description,
          categoryId: row.categoryId,
          installments: line.installment?.total,
        },
        {
          source: capture.source,
          imageUri: capture.imageUri,
          aiConfidence: extraction.confidence,
          installmentStart: line.installment?.current,
        },
      );
    });
    dispatch({ type: 'addTransactions', transactions });
    finish();
  };

  return (
    <>
      <Card>
        <Subtitle>{extraction.issuer ?? 'Fatura'}</Subtitle>
        {extraction.dueDate && <Muted>Vencimento: {formatDate(extraction.dueDate)}</Muted>}
        <Muted>Toque em uma compra para trocar a categoria. Desmarque o que não quer lançar.</Muted>
      </Card>
      <Card>
        {extraction.transactions.map((line, i) => {
          const row = rows[i];
          return (
            <View key={i} style={{ gap: 8, paddingVertical: 8, borderTopWidth: i ? 1 : 0, borderTopColor: palette.border }}>
              <Row>
                <Pressable accessibilityRole="checkbox" onPress={() => update(i, { selected: !row.selected })}>
                  <Icon name={row.selected ? 'check' : 'circle'} color={row.selected ? palette.primary : palette.muted} />
                </Pressable>
                <Pressable style={{ flex: 1 }} onPress={() => setEditing(editing === i ? null : i)}>
                  <Text style={{ fontWeight: '600', color: palette.text }}>{line.description}</Text>
                  <Muted>
                    {formatDate(line.date)} · {categoriesFor('saida').find((c) => c.id === row.categoryId)?.label}
                    {line.installment ? ` · parcela ${line.installment.current}/${line.installment.total}` : ''}
                  </Muted>
                </Pressable>
                <Text style={{ fontWeight: '700', color: palette.expense }}>{formatBRL(line.amount)}</Text>
              </Row>
              {editing === i && (
                <View style={{ flexDirection: 'row', flexWrap: 'wrap', gap: 6 }}>
                  {categoriesFor('saida').map((c) => (
                    <Chip
                      key={c.id}
                      label={c.label}
                      color={c.color}
                      selected={row.categoryId === c.id}
                      onPress={() => {
                        update(i, { categoryId: c.id });
                        setEditing(null);
                      }}
                    />
                  ))}
                </View>
              )}
            </View>
          );
        })}
      </Card>
      <Muted>Compras parceladas geram as parcelas restantes nos próximos meses.</Muted>
      <Row>
        <Button
          label="Cancelar"
          variant="secondary"
          style={{ flex: 1 }}
          onPress={() => {
            clearPendingCapture();
            router.back();
          }}
        />
        <Button label={`Salvar ${formatBRL(total)}`} style={{ flex: 1 }} onPress={save} testID="btn-salvar-fatura" />
      </Row>
    </>
  );
}
