import { runLocal } from '@/lib/ai/local';
import { AiRequest, AiResponse } from '@/lib/ai/schemas';
import { providerConfig, runWithModel } from '@/lib/ai/server';

const TASKS = ['receipt', 'invoice', 'spoken-transaction', 'shopping-list'];
const MAX_IMAGE_BASE64 = 8 * 1024 * 1024;
const MAX_BODY_BYTES = MAX_IMAGE_BASE64 + 64 * 1024;
const MAX_TEXT = 5000;

export async function POST(request: Request) {
  const declaredLength = Number(request.headers.get('content-length') ?? 0);
  if (declaredLength > MAX_BODY_BYTES) {
    return Response.json({ error: 'Requisição muito grande' }, { status: 413 });
  }
  let body: AiRequest;
  try {
    body = await request.json();
  } catch {
    return Response.json({ error: 'JSON inválido' }, { status: 400 });
  }
  if (!TASKS.includes(body.task) || !/^\d{4}-\d{2}-\d{2}$/.test(body.today ?? '')) {
    return Response.json({ error: 'Requisição inválida' }, { status: 400 });
  }
  if (typeof body.text === 'string' && body.text.length > MAX_TEXT) {
    return Response.json({ error: 'Texto muito longo' }, { status: 413 });
  }
  if (body.imageBase64 && body.imageBase64.length > MAX_IMAGE_BASE64) {
    return Response.json({ error: 'Imagem muito grande' }, { status: 413 });
  }

  const config = providerConfig();
  if (!config) {
    return Response.json({ mode: 'simulado', data: runLocal(body) } satisfies AiResponse);
  }
  try {
    const data = await runWithModel(body, config);
    return Response.json({ mode: 'ia', data } satisfies AiResponse);
  } catch (error) {
    const message = error instanceof Error ? error.message : 'Erro desconhecido';
    return Response.json({ error: message }, { status: 502 });
  }
}
