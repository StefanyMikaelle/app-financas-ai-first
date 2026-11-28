# Instruções para o GitHub Copilot — Fina

App brasileiro de finanças pessoais, AI First. Textos de interface em português do Brasil, valores em BRL.

## Estrutura
- `backend/`: Kotlin + Spring Boot 4 (Web MVC, Data JPA, Security com JWT HS256, Validation). Pacotes: `auth`, `finance` (lançamentos, categorias, painel), `goals`, `shopping`, `ai`, `common`.
- `app-android/`: Kotlin + Jetpack Compose + Material 3, Retrofit + kotlinx.serialization, DataStore para a sessão. Telas em `ui/screens/`.

## Regras
- Chaves de IA ficam só no backend. O app nunca chama OpenAI/Azure diretamente.
- Todo endpoint novo filtra por `jwt.userId`; nunca retorne dados de outro usuário.
- Dinheiro no backend é `BigDecimal` com 2 casas (`toMoney()`); parcelas são divididas em centavos e o resto vai para as primeiras.
- Texto enviado à IA passa por `Privacy.mask`. Respostas da IA passam por `AiProvider.sanitize` (valores inválidos viram padrões seguros).
- Toda extração da IA é confirmada pelo usuário na tela Confirmar antes de salvar.
- Sem chave configurada, `LocalAi` responde em modo simulado; mantenha-o funcionando para testes e desenvolvimento.
- Rode `./gradlew test` no backend e `./gradlew assembleDebug` no app antes de abrir PR.
