> **Versão anterior.** Este guia é do app que consumia a API v1 ([PR #4](https://github.com/StefanyMikaelle/app-financas-ai-first/pull/4)). O app atual funciona offline: veja [app-offline.md](app-offline.md).

# Teste integrado: app Android + Fina API v1 (dados mockados)

O app (`app-android/`) chama a API (`api/`) por HTTP. A API usa H2 em memória com dados de exemplo, então não precisa de banco nem de chave de IA.

```
App Android (emulador) ──HTTP──> http://10.0.2.2:8080 ──> Fina API (seu computador, porta 8080) ──> H2 em memória
```

`10.0.2.2` é o endereço do seu computador visto de dentro do emulador do Android.

## 1. Pré-requisitos

- JDK 17 ou mais novo.
- Android Studio (Ladybug ou mais novo), com um emulador criado (Device Manager → Pixel, API 35).

## 2. Subir a API

```bash
cd api
./gradlew bootRun          # Windows: gradlew.bat bootRun
```

Espere aparecer `Started FinaApiApplicationKt`. Confira:

```bash
curl http://localhost:8080/api/summary
```

## 3. Rodar o app

1. No Android Studio: **File → Open → pasta `app-android/`**. Espere o Gradle sincronizar.
2. Inicie o emulador e clique em **Run ▶** (configuração `app`).

Pelo terminal, com o emulador aberto:

```bash
cd app-android
./gradlew installDebug     # Windows: gradlew.bat installDebug
```

O app já vem apontando para `http://10.0.2.2:8080/`. O endereço aparece e pode ser trocado no fim da tela **Início**.

### Celular físico

1. Suba a API aceitando conexões da rede: `SERVER_ADDRESS=0.0.0.0 ./gradlew bootRun` (PowerShell: `$env:SERVER_ADDRESS="0.0.0.0"; .\gradlew.bat bootRun`).
2. Celular e computador na mesma rede Wi-Fi; libere a porta 8080 no firewall.
3. No app, em **Início → Alterar endereço**, use `http://IP-DO-COMPUTADOR:8080/` (veja o IP com `ipconfig` ou `ip addr`).

## 4. Roteiro de teste integrado

Faça com a API recém-iniciada. Cada passo diz o que o app chama na API e como conferir do lado do backend.

| # | No app | Endpoint chamado | O que esperar | Conferir na API |
|---|---|---|---|---|
| 1 | Abrir a aba **Início** | `GET /api/summary?month=` (mês atual e 2 anteriores) | Entradas, despesas, saldo, rosca por categoria e barras de 3 meses com os dados de exemplo | `curl "localhost:8080/api/summary?month=AAAA-MM"` dá os mesmos valores |
| 2 | Setas ◀ ▶ do mês | `GET /api/summary?month=` | Valores mudam conforme o mês | — |
| 3 | **Lançamentos** | `GET /api/transactions?month=` | Lista do mês, com parcelas como "parcela 3/10" | `curl "localhost:8080/api/transactions?month=AAAA-MM"` |
| 4 | **+ Novo lançamento**: Despesa, 45,90, "Pizza no sábado", categoria "Sugerir automaticamente" | `POST /api/transactions` → 201 | Mensagem "Salvo em Alimentação."; item aparece na lista | Aparece no `GET /api/transactions` |
| 5 | Repetir o passo 4 igual | `POST` → 409 | Janela "Parece repetido" com o lançamento existente | — |
| 6 | Na janela, **Salvar mesmo assim** | `POST` com `confirmDuplicate=true` → 201 | Agora há dois lançamentos iguais | — |
| 7 | Novo lançamento: Despesa, 900, "Celular novo", 3 parcelas | `POST` → 201 | "Salvo em 3 parcelas (Compras)."; ◀ ▶ mostra 1/3, 2/3 e 3/3 em meses seguidos | 3 linhas com o mesmo `installment_group` no H2 |
| 8 | Novo lançamento: Entrada, 350, "Pix recebido do freela" | `POST` → 201 | Categoria "Outras entradas"; **Início** soma em Entradas | — |
| 9 | Novo lançamento com valor 0 | `POST` → 400 | Mensagem de erro da API na janela | — |
| 10 | Novo lançamento com 73 parcelas | `POST` → 400 | Mensagem de erro da API | — |
| 11 | **Recibo → Tirar foto do recibo** (no emulador a câmera mostra uma cena virtual) | `POST /api/receipts/read` | Cartão "Confira antes de salvar" com estabelecimento, itens, confiança e categoria sugerida. Nada é salvo ainda | `GET /api/transactions` não mudou |
| 12 | Ou digitar um texto (ex.: `recibo-123`) e **Ler texto** | `POST /api/receipts/read` | Mesmo texto = mesmo recibo de exemplo (leitor simulado) | — |
| 13 | Ajustar campos e **Confirmar e salvar** | `POST /api/transactions` → 201 | Vai para Lançamentos com o recibo salvo | — |
| 14 | Ler o mesmo recibo de novo | `POST /api/receipts/read` | Aviso "já existe um lançamento parecido"; ao salvar, janela de repetido (409) | — |
| 15 | **Metas → Nova meta**: "Viagem", 2400, prazo daqui a 1 ano | `POST /api/goals` → 201 | Cartão com plano por mês/semana/dia | `curl localhost:8080/api/goals` |
| 16 | Prazo de hoje ou passado | `POST /api/goals` → 422 | Mensagem da API sobre o prazo | — |
| 17 | **Depositar** 200 na meta | `POST /api/goals/{id}/deposits` → 200 | Progresso e plano recalculados | — |
| 18 | Depositar o que falta | `POST .../deposits` | "Meta concluída!" e o campo de depósito some | — |
| 19 | Parar a API e puxar a tela | — | "Sem conexão com a API..." | — |
| 20 | Subir a API de novo | — | Dados voltam aos de exemplo (H2 é apagado ao parar) | — |

Para olhar as tabelas durante o teste: http://localhost:8080/h2-console (JDBC URL `jdbc:h2:mem:fina`, usuário `sa`, sem senha).

## 5. Testes automáticos

```bash
cd api && ./gradlew test                       # 45 testes do backend
cd app-android && ./gradlew testDebugUnitTest  # 6 testes: o app entende as respostas reais da API
```

## 6. Problemas comuns

| Sintoma | Causa | Solução |
|---|---|---|
| "Sem conexão com a API" no emulador | API parada ou endereço errado | Suba a API; endereço `http://10.0.2.2:8080/` |
| "Sem conexão" no celular | API escutando só em 127.0.0.1 | `SERVER_ADDRESS=0.0.0.0`, mesma rede e firewall liberado |
| Lista vazia no mês | Dados de exemplo só existem nos últimos 3 meses | Use ◀ para voltar |
| Meta com prazo dá erro | Prazo precisa ser futuro | Use `AAAA-MM-DD` depois de hoje |
