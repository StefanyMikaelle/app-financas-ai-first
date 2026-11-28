import * as ImagePicker from 'expo-image-picker';
import { router } from 'expo-router';
import { useState } from 'react';
import { Platform, Text } from 'react-native';

import { Icon } from '@/components/Icon';
import { VoiceInput } from '@/components/VoiceInput';
import { Button, Card, Chip, Muted, Row, Screen, Subtitle } from '@/components/ui';
import { palette } from '@/constants/Colors';
import { runAi } from '@/lib/ai/client';
import { setPendingCapture } from '@/lib/pending';

type DocKind = 'receipt' | 'invoice';

const PICKER_OPTIONS: ImagePicker.ImagePickerOptions = { mediaTypes: ['images'], base64: true, quality: 0.6 };

export default function CaptureScreen() {
  const [kind, setKind] = useState<DocKind>('receipt');
  const [loading, setLoading] = useState<'foto' | 'imagem' | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [voiceLoading, setVoiceLoading] = useState(false);

  const process = async (source: 'foto' | 'imagem') => {
    setError(null);
    try {
      if (source === 'foto' && Platform.OS !== 'web') {
        const permission = await ImagePicker.requestCameraPermissionsAsync();
        if (!permission.granted) return setError('Permita o acesso à câmera para fotografar.');
      }
      const result =
        source === 'foto'
          ? await ImagePicker.launchCameraAsync(PICKER_OPTIONS)
          : await ImagePicker.launchImageLibraryAsync(PICKER_OPTIONS);
      if (result.canceled || !result.assets?.[0]) return;
      const asset = result.assets[0];

      setLoading(source);
      const response = await runAi(kind, {
        imageBase64: asset.base64 ?? undefined,
        mimeType: asset.mimeType ?? 'image/jpeg',
      });
      setPendingCapture({ mode: response.mode, source, imageUri: asset.uri, extraction: response.data });
      router.push('/confirmar');
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Não foi possível ler a imagem.');
    } finally {
      setLoading(null);
    }
  };

  const processSpeech = async (text: string) => {
    setError(null);
    setVoiceLoading(true);
    try {
      const { mode, data } = await runAi('spoken-transaction', { text });
      if (!data.amount) return setError('Não encontrei o valor. Ex.: "gastei 45 reais no Uber ontem".');
      setPendingCapture({
        mode,
        source: 'voz',
        extraction: {
          kind: 'receipt',
          type: data.type,
          merchant: data.description,
          description: data.description,
          date: data.date,
          total: data.amount,
          categoryId: data.categoryId,
          installments: data.installments,
          items: [],
          confidence: data.confidence,
        },
      });
      router.push('/confirmar');
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Não foi possível entender.');
    } finally {
      setVoiceLoading(false);
    }
  };

  return (
    <Screen>
      <Card>
        <Row>
          <Icon name="mic" color={palette.primary} />
          <Subtitle>Falar ou digitar um lançamento</Subtitle>
        </Row>
        <VoiceInput
          placeholder='Ex.: "gastei 45 reais no Uber ontem" ou "recebi 3 mil de salário"'
          submitLabel="Entender com IA"
          loading={voiceLoading}
          onSubmit={processSpeech}
          testID="input-voz"
        />
      </Card>
      <Card>
        <Subtitle>Foto de recibo ou fatura</Subtitle>
        <Row>
          <Chip label="Recibo / cupom / comprovante" selected={kind === 'receipt'} onPress={() => setKind('receipt')} />
          <Chip label="Fatura do cartão" selected={kind === 'invoice'} onPress={() => setKind('invoice')} />
        </Row>
        <Muted>
          {kind === 'receipt'
            ? 'A IA lê valor, data, estabelecimento, itens e sugere a categoria.'
            : 'A IA lê todas as compras da fatura, inclusive parcelas (ex.: PARC 03/10).'}
        </Muted>
      </Card>
      <Button
        label="Tirar foto"
        icon={<Icon name="camera" color="#fff" />}
        loading={loading === 'foto'}
        disabled={loading !== null}
        onPress={() => process('foto')}
        testID="btn-tirar-foto"
      />
      <Button
        label="Enviar imagem da galeria"
        variant="secondary"
        icon={<Icon name="image" color={palette.primary} />}
        loading={loading === 'imagem'}
        disabled={loading !== null}
        onPress={() => process('imagem')}
        testID="btn-enviar-imagem"
      />
      {loading && <Muted style={{ textAlign: 'center' }}>Lendo a imagem com IA…</Muted>}
      {error && <Text style={{ color: palette.expense }}>{error}</Text>}
      <Card style={{ backgroundColor: palette.primarySoft, borderColor: palette.primarySoft }}>
        <Row>
          <Icon name="sparkles" color={palette.primary} />
          <Subtitle>Dica</Subtitle>
        </Row>
        <Muted>Você sempre confirma antes de salvar. Se corrigir a categoria, o Fina aprende para as próximas vezes.</Muted>
      </Card>
    </Screen>
  );
}
