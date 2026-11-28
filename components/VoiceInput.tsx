import { useState } from 'react';
import { Pressable, Text, TextInput, View } from 'react-native';

import { Icon } from '@/components/Icon';
import { Button, Muted, styles } from '@/components/ui';
import { useSpeechToText } from '@/components/useSpeechToText';
import { palette } from '@/constants/Colors';

export function VoiceInput({
  placeholder,
  submitLabel,
  loading,
  onSubmit,
  multiline,
  testID,
}: {
  placeholder: string;
  submitLabel: string;
  loading?: boolean;
  onSubmit: (text: string) => void | Promise<void>;
  multiline?: boolean;
  testID?: string;
}) {
  const [text, setText] = useState('');
  const speech = useSpeechToText((spoken) => setText((prev) => (prev ? `${prev}, ${spoken}` : spoken)));

  const submit = async () => {
    if (!text.trim()) return;
    await onSubmit(text.trim());
    setText('');
  };

  return (
    <View style={{ gap: 8 }}>
      <View style={{ flexDirection: 'row', gap: 8, alignItems: 'flex-start' }}>
        <TextInput
          testID={testID}
          value={text}
          onChangeText={setText}
          placeholder={placeholder}
          placeholderTextColor="#94a3b8"
          multiline={multiline}
          onSubmitEditing={multiline ? undefined : submit}
          style={[styles.input, { flex: 1, minHeight: multiline ? 72 : undefined }]}
        />
        {speech.supported && (
          <Pressable
            accessibilityRole="button"
            accessibilityLabel={speech.listening ? 'Parar de ouvir' : 'Falar'}
            onPress={speech.listening ? speech.stop : speech.start}
            style={{
              width: 46,
              height: 46,
              borderRadius: 23,
              alignItems: 'center',
              justifyContent: 'center',
              backgroundColor: speech.listening ? palette.expense : palette.primarySoft,
            }}>
            <Icon name="mic" color={speech.listening ? '#fff' : palette.primary} />
          </Pressable>
        )}
      </View>
      {speech.listening && <Text style={{ color: palette.expense }}>Ouvindo… fale agora.</Text>}
      {speech.error && <Text style={{ color: palette.expense }}>{speech.error}</Text>}
      {!speech.supported && <Muted>Dica: use o microfone do teclado do celular para ditar.</Muted>}
      <Button label={submitLabel} onPress={submit} loading={loading} disabled={!text.trim()} />
    </View>
  );
}
