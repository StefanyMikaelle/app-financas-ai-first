import { todayISO } from '../format';
import { maskSensitive } from '../privacy';
import { runLocal } from './local';
import { AiRequest, AiResponse, AiTask } from './schemas';

const API_URL = `${process.env.EXPO_PUBLIC_API_URL ?? ''}/api/ai`;

export async function runAi<T extends AiTask>(
  task: T,
  input: { text?: string; imageBase64?: string; mimeType?: string },
): Promise<AiResponse<T>> {
  const request: AiRequest & { task: T } = {
    task,
    today: todayISO(),
    ...input,
    text: input.text ? maskSensitive(input.text) : undefined,
  };
  try {
    const response = await fetch(API_URL, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(request),
    });
    const json = await response.json();
    if (!response.ok) throw new Error(json.error ?? `Erro ${response.status}`);
    return json as AiResponse<T>;
  } catch (error) {
    if (error instanceof TypeError) {
      return { mode: 'simulado', data: runLocal(request) };
    }
    throw error;
  }
}
