import { systemPrompt } from './prompts';
import { AiRequest, AiTask, AiTaskResult, schemaFor } from './schemas';

interface ProviderConfig {
  url: string;
  headers: Record<string, string>;
  model?: string;
}

export function providerConfig(env: Record<string, string | undefined> = process.env): ProviderConfig | null {
  if (env.AZURE_OPENAI_ENDPOINT && env.AZURE_OPENAI_API_KEY && env.AZURE_OPENAI_DEPLOYMENT) {
    const version = env.AZURE_OPENAI_API_VERSION ?? '2024-10-21';
    const endpoint = env.AZURE_OPENAI_ENDPOINT.replace(/\/$/, '');
    return {
      url: `${endpoint}/openai/deployments/${env.AZURE_OPENAI_DEPLOYMENT}/chat/completions?api-version=${version}`,
      headers: { 'api-key': env.AZURE_OPENAI_API_KEY },
    };
  }
  if (env.OPENAI_API_KEY) {
    return {
      url: `${(env.OPENAI_BASE_URL ?? 'https://api.openai.com/v1').replace(/\/$/, '')}/chat/completions`,
      headers: { Authorization: `Bearer ${env.OPENAI_API_KEY}` },
      model: env.OPENAI_MODEL ?? 'gpt-4o-mini',
    };
  }
  return null;
}

export async function runWithModel<T extends AiTask>(
  request: AiRequest & { task: T },
  config: ProviderConfig,
): Promise<AiTaskResult[T]> {
  const userContent: unknown[] = [];
  if (request.text) userContent.push({ type: 'text', text: request.text });
  if (request.imageBase64) {
    userContent.push({
      type: 'image_url',
      image_url: { url: `data:${request.mimeType ?? 'image/jpeg'};base64,${request.imageBase64}` },
    });
  }
  if (userContent.length === 0) throw new Error('Envie um texto ou uma imagem.');

  const response = await fetch(config.url, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', ...config.headers },
    body: JSON.stringify({
      ...(config.model ? { model: config.model } : {}),
      temperature: 0,
      response_format: { type: 'json_object' },
      messages: [
        { role: 'system', content: systemPrompt(request.task, request.today) },
        { role: 'user', content: userContent },
      ],
    }),
  });
  if (!response.ok) throw new Error(`Falha no provedor de IA (${response.status})`);

  const payload = await response.json();
  const content: string = payload.choices?.[0]?.message?.content ?? '{}';
  const json = JSON.parse(content);
  if (request.task === 'receipt' || request.task === 'invoice') json.kind = request.task;
  return schemaFor[request.task].parse(json) as AiTaskResult[T];
}
