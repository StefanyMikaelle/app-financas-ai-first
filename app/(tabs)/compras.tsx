import * as ImagePicker from 'expo-image-picker';
import { useState } from 'react';
import { Platform, Pressable, Text, View } from 'react-native';

import { AiBadge } from '@/components/AiBadge';
import { Icon } from '@/components/Icon';
import { Button, Card, EmptyState, Muted, Row, Screen, Subtitle } from '@/components/ui';
import { VoiceInput } from '@/components/VoiceInput';
import { palette } from '@/constants/Colors';
import { runAi } from '@/lib/ai/client';
import { AiMode, ShoppingListExtraction } from '@/lib/ai/schemas';
import { formatBRL, uid } from '@/lib/format';
import { estimateItemPrice, listTotals } from '@/lib/shopping';
import { useStore } from '@/lib/store';
import { ShoppingItem } from '@/lib/types';

const PICKER_OPTIONS: ImagePicker.ImagePickerOptions = { mediaTypes: ['images'], base64: true, quality: 0.6 };

export default function ShoppingScreen() {
  const { state, dispatch } = useStore();
  const [loading, setLoading] = useState<'texto' | 'foto' | 'imagem' | null>(null);
  const [mode, setMode] = useState<AiMode | null>(null);
  const [error, setError] = useState<string | null>(null);

  const addItems = (data: ShoppingListExtraction, aiMode: AiMode) => {
    const items: ShoppingItem[] = data.items.map((item) => ({
      id: uid(),
      name: item.name,
      quantity: item.quantity,
      unit: item.unit,
      purchased: false,
      estimatedPrice: estimateItemPrice({ name: item.name, quantity: item.unit && /^(kg|g|ml)$/i.test(item.unit) ? 1 : item.quantity }, state.transactions),
    }));
    dispatch({ type: 'addShoppingItems', items });
    setMode(aiMode);
  };

  const fromText = async (text: string) => {
    setError(null);
    setLoading('texto');
    try {
      const { mode: aiMode, data } = await runAi('shopping-list', { text });
      addItems(data, aiMode);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Não foi possível entender a lista.');
    } finally {
      setLoading(null);
    }
  };

  const fromImage = async (source: 'foto' | 'imagem') => {
    setError(null);
    try {
      if (source === 'foto' && Platform.OS !== 'web') {
        const permission = await ImagePicker.requestCameraPermissionsAsync();
        if (!permission.granted) return setError('Permita o acesso à câmera.');
      }
      const result =
        source === 'foto'
          ? await ImagePicker.launchCameraAsync(PICKER_OPTIONS)
          : await ImagePicker.launchImageLibraryAsync(PICKER_OPTIONS);
      if (result.canceled || !result.assets?.[0]) return;
      setLoading(source);
      const asset = result.assets[0];
      const { mode: aiMode, data } = await runAi('shopping-list', {
        imageBase64: asset.base64 ?? undefined,
        mimeType: asset.mimeType ?? 'image/jpeg',
      });
      addItems(data, aiMode);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Não foi possível ler a lista.');
    } finally {
      setLoading(null);
    }
  };

  const items = state.shoppingItems;
  const pending = items.filter((i) => !i.purchased);
  const purchased = items.filter((i) => i.purchased);
  const totals = listTotals(items);

  return (
    <Screen>
      <Card>
        <Subtitle>Monte sua lista com IA</Subtitle>
        <VoiceInput
          placeholder='Fale ou digite: "arroz, 2 litros de leite, café e sabão em pó"'
          submitLabel="Adicionar itens"
          loading={loading === 'texto'}
          onSubmit={fromText}
          multiline
          testID="input-lista"
        />
        <Row>
          <Button
            label="Foto da lista"
            variant="secondary"
            icon={<Icon name="camera" color={palette.primary} />}
            style={{ flex: 1 }}
            loading={loading === 'foto'}
            disabled={loading !== null}
            onPress={() => fromImage('foto')}
          />
          <Button
            label="Enviar imagem"
            variant="secondary"
            icon={<Icon name="image" color={palette.primary} />}
            style={{ flex: 1 }}
            loading={loading === 'imagem'}
            disabled={loading !== null}
            onPress={() => fromImage('imagem')}
          />
        </Row>
        <Muted>Funciona com lista escrita à mão, print do WhatsApp ou foto de bloco de notas.</Muted>
        {mode && <AiBadge mode={mode} />}
        {error && <Text style={{ color: palette.expense }}>{error}</Text>}
      </Card>

      {items.length === 0 ? (
        <EmptyState title="Lista vazia" description="Dite, fotografe ou envie a imagem da sua lista de compras." />
      ) : (
        <>
          <Row>
            <Card style={{ flex: 1 }}>
              <Muted>Estimativa</Muted>
              <Text style={{ fontSize: 18, fontWeight: '700', color: palette.text }} testID="lista-estimativa">
                {formatBRL(totals.estimated)}
              </Text>
              {totals.unknown > 0 && <Muted>{totals.unknown} sem preço no histórico</Muted>}
            </Card>
            <Card style={{ flex: 1 }}>
              <Muted>Pago (recibos)</Muted>
              <Text style={{ fontSize: 18, fontWeight: '700', color: palette.text }}>{formatBRL(totals.paid)}</Text>
              <Muted>
                {purchased.length}/{items.length} comprados
              </Muted>
            </Card>
          </Row>
          <Card>
            <Subtitle>A comprar ({pending.length})</Subtitle>
            {pending.map((item) => (
              <ItemRow key={item.id} item={item} />
            ))}
            {pending.length === 0 && <Muted>Tudo comprado!</Muted>}
          </Card>
          {purchased.length > 0 && (
            <Card>
              <Row style={{ justifyContent: 'space-between' }}>
                <Subtitle>Comprados ({purchased.length})</Subtitle>
                <Button label="Limpar" variant="ghost" onPress={() => dispatch({ type: 'clearPurchased' })} />
              </Row>
              {purchased.map((item) => (
                <ItemRow key={item.id} item={item} />
              ))}
            </Card>
          )}
          <Muted style={{ textAlign: 'center' }}>
            Ao fotografar o recibo do mercado na aba Capturar, os itens da lista são marcados automaticamente.
          </Muted>
        </>
      )}
    </Screen>
  );
}

function ItemRow({ item }: { item: ShoppingItem }) {
  const { dispatch } = useStore();
  const price = item.paidPrice ?? item.estimatedPrice;
  return (
    <View style={{ flexDirection: 'row', alignItems: 'center', gap: 10, paddingVertical: 6 }}>
      <Pressable
        accessibilityRole="checkbox"
        accessibilityState={{ checked: item.purchased }}
        onPress={() => dispatch({ type: 'updateShoppingItems', items: [{ ...item, purchased: !item.purchased }] })}>
        <Icon name={item.purchased ? 'check' : 'circle'} color={item.purchased ? palette.income : palette.muted} />
      </Pressable>
      <Text
        style={{
          flex: 1,
          color: item.purchased ? palette.muted : palette.text,
          textDecorationLine: item.purchased ? 'line-through' : 'none',
        }}>
        {item.quantity !== 1 || item.unit ? `${item.quantity}${item.unit ? ` ${item.unit}` : '×'} ` : ''}
        {item.name}
      </Text>
      {price !== undefined && (
        <Text style={{ color: palette.muted }}>
          {item.paidPrice !== undefined ? '' : '≈ '}
          {formatBRL(price)}
        </Text>
      )}
      <Pressable accessibilityLabel="Remover item" onPress={() => dispatch({ type: 'removeShoppingItem', id: item.id })}>
        <Icon name="trash" color={palette.muted} size={18} />
      </Pressable>
    </View>
  );
}
