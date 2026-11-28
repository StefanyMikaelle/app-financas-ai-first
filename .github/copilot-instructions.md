Este é o Fina, um app de finanças pessoais AI First em React Native + Expo (SDK 58) + TypeScript com Expo Router.

- Idioma da interface: português do Brasil; moeda BRL (R$); datas internas em `AAAA-MM-DD`.
- Telas ficam em `app/` (Expo Router). Lógica de domínio fica em `lib/` e deve ser pura e testável.
- Toda chamada de IA passa por `lib/ai/client.ts` → rota `app/api/ai+api.ts`. Chaves de API ficam só no servidor (variáveis sem `EXPO_PUBLIC_`).
- Toda resposta de IA é validada com os schemas zod de `lib/ai/schemas.ts` e o usuário sempre confirma antes de salvar.
- Mascare cartão/CPF com `maskSensitive` antes de enviar texto para a IA.
- Estado global em `lib/store.tsx` (reducer + AsyncStorage). Não acesse AsyncStorage direto nas telas.
- Use `npx expo install` para dependências. Rode `npm run typecheck`, `npm run lint` e `npm test` antes de concluir.
