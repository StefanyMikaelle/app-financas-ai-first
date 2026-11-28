# Fina — app de finanças AI First (Kotlin)

Fotografe recibos e faturas, fale seus gastos, acompanhe metas e listas de compras. A IA lê tudo no servidor.

| Pasta | O que é |
|---|---|
| `backend/` | API Kotlin + Spring Boot 4: login JWT, lançamentos com parcelas, metas, lista de compras, painel e IA (OpenAI/Azure ou modo simulado) |
| `app-android/` | App Android nativo em Kotlin + Jetpack Compose |

## Rodar o backend

Requer Java 17.

```bash
cd backend
export FINA_JWT_SECRET="$(openssl rand -base64 48)"  # gere um segredo próprio e guarde-o fora do git
./gradlew bootRun
```

- Sem configuração, usa banco H2 em arquivo (`backend/data/`).
- PostgreSQL: `docker compose up -d db` e defina `DATABASE_URL=jdbc:postgresql://localhost:5432/fina`, `DATABASE_USER=fina`, `DATABASE_PASSWORD=fina`.
- IA real (opcional): defina `OPENAI_API_KEY` **ou** `AZURE_OPENAI_ENDPOINT`, `AZURE_OPENAI_API_KEY` e `AZURE_OPENAI_DEPLOYMENT`. Sem chave, a IA roda em modo simulado (fotos viram recibos de exemplo; frases são lidas por um interpretador local em português).
- Limite de leituras por IA: `FINA_AI_REQUESTS_PER_HOUR` (padrão 60 por usuário). Números com 11+ dígitos (CPF, cartão) são ocultados antes de ir à IA.
- Testes: `./gradlew test`.

## Rodar o app Android

Abra `app-android/` no Android Studio e rode no emulador, ou:

```bash
cd app-android
./gradlew installDebug
```

A versão de depuração aceita HTTP para testes locais; a versão de release só aceita HTTPS. No emulador, o servidor padrão é `http://10.0.2.2:8080/` (o seu computador). Num celular real, troque o endereço na tela de login pelo IP do computador na mesma rede Wi-Fi (ex.: `http://192.168.0.10:8080/`).

## API

Todas as rotas exceto `/api/auth/*` e `/api/health` exigem `Authorization: Bearer <token>`.

| Rota | Função |
|---|---|
| `POST /api/auth/register`, `POST /api/auth/login` | Cadastro e login (retorna JWT) |
| `GET /api/dashboard` | Totais do mês, saldo acumulado, gastos por categoria, série de 6 meses e insights |
| `GET/POST/PUT/DELETE /api/transactions` | Lançamentos; `POST` aceita vários rascunhos, parcelas e regras de categoria aprendidas |
| `POST /api/ai/{receipt,invoice,spoken-transaction,shopping-list}` | Leitura por IA de imagem (base64) ou texto, com alerta de duplicidade |
| `/api/goals` (+ `/parse`, `/{id}/deposit`, `/{id}/simulation`) | Metas, plano de economia e simulador de cortes |
| `/api/shopping` (+ `/items`, `/reconcile`) | Lista de compras com estimativa pelo histórico e conciliação com recibos |
