# Fina — Finanças AI First

App de finanças pessoais em que a IA é a interface principal: fotografe recibos e faturas, fale seus gastos, dite ou fotografe a lista de compras, e acompanhe metas e gráficos.

Especificação completa e prompts para o GitHub Copilot: [`LISTA_AI_FIRST.md`](./LISTA_AI_FIRST.md).

## Etapas implementadas

| Etapa | O que entrega |
|---|---|
| 1 | Abas (Início, Lançamentos, Capturar, Metas, Compras), armazenamento local e lançamento manual |
| 2 | Foto/imagem de recibo ou fatura → rota `/api/ai` (Azure OpenAI, OpenAI ou modo simulado) |
| 3 | Tela de confirmação, parcelas futuras, alerta de duplicidade e regras de categoria aprendidas |
| 4 | Painel com gráfico de rosca por categoria, barras entradas × saídas e resumo da IA |
| 5 | Metas com aporte mensal/semanal/diário, criação por frase e simulador de cortes |
| 6 | Lançamento por voz e lista de compras por voz, foto ou imagem, com estimativa e conciliação com o recibo |

## Rodando

```bash
npm install
cp .env.example .env   # opcional: preencha a chave da Azure OpenAI ou OpenAI
npx expo start          # w = web, ou escaneie o QR code no Expo Go
```

Sem chave, a IA roda em **modo simulado**: fotos geram recibos/faturas de exemplo e frases são interpretadas por um parser local em português.

O reconhecimento de voz usa a Web Speech API no navegador. No celular, use o microfone do teclado (reconhecimento nativo exige um development build com `expo-speech-recognition`).

## Qualidade

```bash
npm run typecheck
npm run lint
npm test
```

## Estrutura

- `app/` — telas (Expo Router) e `app/api/ai+api.ts` (rota de IA no servidor)
- `lib/ai/` — prompts, schemas zod, cliente, provedor (Azure/OpenAI) e fallback local
- `lib/` — store, categorias, parcelas, metas, insights, lista de compras, privacidade
- `components/` — UI, gráficos (react-native-svg), entrada por voz
