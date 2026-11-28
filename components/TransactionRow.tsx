import { Image, Pressable, Text, View } from 'react-native';

import { styles as ui } from '@/components/ui';
import { palette } from '@/constants/Colors';
import { CATEGORY_MAP } from '@/lib/categories';
import { formatBRL, formatDate } from '@/lib/format';
import { Transaction } from '@/lib/types';

const SOURCE_LABEL: Record<Transaction['source'], string> = {
  foto: 'Foto',
  imagem: 'Imagem',
  voz: 'Voz',
  texto: 'Texto',
  manual: 'Manual',
};

export function TransactionRow({ transaction, onLongPress }: { transaction: Transaction; onLongPress?: () => void }) {
  const category = CATEGORY_MAP[transaction.categoryId];
  const isIncome = transaction.type === 'entrada';
  return (
    <Pressable onLongPress={onLongPress} style={{ flexDirection: 'row', alignItems: 'center', gap: 12, paddingVertical: 10 }}>
      {transaction.imageUri ? (
        <Image source={{ uri: transaction.imageUri }} style={{ width: 40, height: 40, borderRadius: 8 }} />
      ) : (
        <View style={{ width: 40, height: 40, borderRadius: 20, backgroundColor: category.color, opacity: 0.9 }} />
      )}
      <View style={{ flex: 1 }}>
        <Text style={{ fontSize: 15, fontWeight: '600', color: palette.text }} numberOfLines={1}>
          {transaction.description}
          {transaction.installment ? ` (${transaction.installment.current}/${transaction.installment.total})` : ''}
        </Text>
        <Text style={ui.muted}>
          {category.label} · {formatDate(transaction.date)} · {SOURCE_LABEL[transaction.source]}
        </Text>
      </View>
      <Text style={{ fontWeight: '700', color: isIncome ? palette.income : palette.expense }}>
        {isIncome ? '+' : '-'} {formatBRL(transaction.amount)}
      </Text>
    </Pressable>
  );
}
