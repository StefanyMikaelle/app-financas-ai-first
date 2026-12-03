# Fina Android (v1, dados mockados)

App em Kotlin + Jetpack Compose que consome a Fina API v1 (`../api`). Sem login: a v1 é de um usuário só.

| Aba | O que faz | Endpoints |
|---|---|---|
| Início | Resumo do mês, despesas por categoria, entradas × despesas de 3 meses, endereço da API | `GET /api/summary` |
| Lançamentos | Lista por mês; novo lançamento com categoria sugerida, parcelas e aviso de repetido (409) | `GET/POST /api/transactions` |
| Recibo | Foto ou texto → leitura simulada → confirmação → salvar | `POST /api/receipts/read`, `POST /api/transactions` |
| Metas | Criar meta, ver plano de economia, depositar | `GET/POST /api/goals`, `POST /api/goals/{id}/deposits` |

Rodar: abra esta pasta no Android Studio e clique em Run, com a API rodando (`cd ../api && ./gradlew bootRun`).
No emulador o app usa `http://10.0.2.2:8080/`; para celular, troque o endereço na aba Início.

Passo a passo do teste integrado: [`docs/teste-integrado.md`](../docs/teste-integrado.md).
