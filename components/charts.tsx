import { Text, View } from 'react-native';
import Svg, { Circle, G } from 'react-native-svg';

import { styles } from '@/components/ui';
import { palette } from '@/constants/Colors';
import { formatBRL, monthLabel } from '@/lib/format';
import { CategorySlice } from '@/lib/insights';

export function DonutChart({ data, size = 180, stroke = 28 }: { data: CategorySlice[]; size?: number; stroke?: number }) {
  const total = data.reduce((sum, d) => sum + d.value, 0);
  const radius = (size - stroke) / 2;
  const circumference = 2 * Math.PI * radius;
  let offset = 0;

  return (
    <View style={{ flexDirection: 'row', flexWrap: 'wrap', alignItems: 'center', gap: 16 }}>
      <View style={{ width: size, height: size, alignItems: 'center', justifyContent: 'center' }}>
        <Svg width={size} height={size}>
          <G rotation={-90} origin={`${size / 2}, ${size / 2}`}>
            <Circle cx={size / 2} cy={size / 2} r={radius} stroke={palette.border} strokeWidth={stroke} fill="none" />
            {total > 0 &&
              data.map((slice) => {
                const length = (slice.value / total) * circumference;
                const circle = (
                  <Circle
                    key={slice.categoryId}
                    cx={size / 2}
                    cy={size / 2}
                    r={radius}
                    stroke={slice.color}
                    strokeWidth={stroke}
                    strokeDasharray={`${length} ${circumference - length}`}
                    strokeDashoffset={-offset}
                    fill="none"
                  />
                );
                offset += length;
                return circle;
              })}
          </G>
        </Svg>
        <View style={{ position: 'absolute', alignItems: 'center' }}>
          <Text style={styles.muted}>Total</Text>
          <Text style={{ fontWeight: '700', fontSize: 16, color: palette.text }}>{formatBRL(total)}</Text>
        </View>
      </View>
      <View style={{ flex: 1, minWidth: 180, gap: 6 }}>
        {data.map((slice) => (
          <View key={slice.categoryId} style={{ flexDirection: 'row', alignItems: 'center', gap: 8 }}>
            <View style={{ width: 10, height: 10, borderRadius: 5, backgroundColor: slice.color }} />
            <Text style={{ flex: 1, color: palette.text }}>{slice.label}</Text>
            <Text style={{ color: palette.text, fontWeight: '600' }}>{formatBRL(slice.value)}</Text>
            <Text style={[styles.muted, { width: 40, textAlign: 'right' }]}>{Math.round((slice.value / total) * 100)}%</Text>
          </View>
        ))}
      </View>
    </View>
  );
}

export function IncomeExpenseBars({
  data,
  height = 140,
}: {
  data: { month: string; income: number; expense: number }[];
  height?: number;
}) {
  const max = Math.max(1, ...data.flatMap((d) => [d.income, d.expense]));
  return (
    <View style={{ gap: 8 }}>
      <View style={{ flexDirection: 'row', alignItems: 'flex-end', justifyContent: 'space-between', height }}>
        {data.map((d) => (
          <View key={d.month} style={{ flex: 1, flexDirection: 'row', alignItems: 'flex-end', justifyContent: 'center', gap: 3 }}>
            <View style={{ width: 12, height: Math.max(2, (d.income / max) * height), backgroundColor: palette.income, borderRadius: 4 }} />
            <View style={{ width: 12, height: Math.max(2, (d.expense / max) * height), backgroundColor: palette.expense, borderRadius: 4 }} />
          </View>
        ))}
      </View>
      <View style={{ flexDirection: 'row', justifyContent: 'space-between' }}>
        {data.map((d) => (
          <Text key={d.month} style={[styles.muted, { flex: 1, textAlign: 'center' }]}>
            {monthLabel(d.month)}
          </Text>
        ))}
      </View>
      <View style={{ flexDirection: 'row', gap: 16, justifyContent: 'center' }}>
        <Legend color={palette.income} label="Entradas" />
        <Legend color={palette.expense} label="Saídas" />
      </View>
    </View>
  );
}

function Legend({ color, label }: { color: string; label: string }) {
  return (
    <View style={{ flexDirection: 'row', alignItems: 'center', gap: 6 }}>
      <View style={{ width: 10, height: 10, borderRadius: 2, backgroundColor: color }} />
      <Text style={styles.muted}>{label}</Text>
    </View>
  );
}
