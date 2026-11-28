import { Text, View } from 'react-native';

import { palette } from '@/constants/Colors';
import { AiMode } from '@/lib/ai/schemas';

export function AiBadge({ mode, confidence }: { mode: AiMode; confidence?: number }) {
  const simulated = mode === 'simulado';
  const pct = confidence !== undefined ? Math.round(confidence * 100) : undefined;
  return (
    <View
      style={{
        alignSelf: 'flex-start',
        flexDirection: 'row',
        gap: 6,
        paddingHorizontal: 10,
        paddingVertical: 4,
        borderRadius: 999,
        backgroundColor: simulated ? palette.warningSoft : palette.primarySoft,
      }}>
      <Text style={{ fontSize: 12, fontWeight: '600', color: simulated ? palette.warning : palette.primary }}>
        {simulated ? 'IA simulada (configure a chave)' : 'Lido pela IA'}
        {pct !== undefined ? ` · confiança ${pct}%` : ''}
      </Text>
    </View>
  );
}
