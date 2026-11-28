import { useRef, useState } from 'react';
import { Platform } from 'react-native';

import { useClientOnlyValue } from '@/components/useClientOnlyValue';

type Recognition = {
  lang: string;
  interimResults: boolean;
  continuous: boolean;
  onresult: ((event: { results: ArrayLike<ArrayLike<{ transcript: string }>> }) => void) | null;
  onerror: ((event: { error: string }) => void) | null;
  onend: (() => void) | null;
  start: () => void;
  stop: () => void;
};

function getRecognitionClass(): (new () => Recognition) | null {
  if (Platform.OS !== 'web' || typeof window === 'undefined') return null;
  const w = window as unknown as Record<string, unknown>;
  return (w.SpeechRecognition ?? w.webkitSpeechRecognition ?? null) as (new () => Recognition) | null;
}

export function useSpeechToText(onResult: (text: string) => void) {
  const supported = useClientOnlyValue(false, getRecognitionClass() !== null);
  const [listening, setListening] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const recognition = useRef<Recognition | null>(null);

  const start = () => {
    const RecognitionClass = getRecognitionClass();
    if (!RecognitionClass) return;
    setError(null);
    const r = new RecognitionClass();
    r.lang = 'pt-BR';
    r.interimResults = false;
    r.continuous = false;
    r.onresult = (event) => {
      const text = Array.from(event.results)
        .map((result) => result[0]?.transcript ?? '')
        .join(' ')
        .trim();
      if (text) onResult(text);
    };
    r.onerror = (event) => setError(event.error === 'not-allowed' ? 'Permita o uso do microfone.' : 'Não entendi, tente de novo.');
    r.onend = () => setListening(false);
    recognition.current = r;
    setListening(true);
    r.start();
  };

  const stop = () => recognition.current?.stop();

  return { supported, listening, error, start, stop };
}
