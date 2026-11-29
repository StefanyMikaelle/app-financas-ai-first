# Fina API v1 — backend com dados mockados

Primeira versão do backend do Fina: Kotlin, Spring Boot 4 e banco H2 em memória, já carregado com dados de exemplo.
Sem login e sem IA real: a leitura de recibos é simulada.

- Raciocínio passo a passo de cada etapa: [RACIOCINIO.md](RACIOCINIO.md)
- Documentação de negócio: [../docs/negocio.md](../docs/negocio.md)

## Rodar

Requisito: Java 17.

```bash
cd api
./gradlew bootRun        # sobe em http://localhost:8080 com os dados mockados
./gradlew test           # testes unitários, de integração e cenários BDD
```

No Windows, use `gradlew.bat bootRun` (ou `.\gradlew bootRun` no PowerShell).

### No IntelliJ IDEA

1. Baixe o branch `devin/1795898696-backend-v1-mock` (o `main` ainda não tem o código).
2. **File → Open** e escolha a pasta `api` (não a raiz do repositório). Confirme "Trust Project".
3. Espere o Gradle sincronizar. Se faltar o Java 17, o Gradle baixa sozinho.
4. Abra `src/main/kotlin/com/fina/api/FinaApiApplication.kt` e clique no ▶ verde ao lado de `fun main`.
5. Teste em http://localhost:8080/api/summary.

Por segurança, o servidor só aceita conexões do próprio computador (`127.0.0.1`); para abrir na rede, use `SERVER_ADDRESS=0.0.0.0`.

Console do banco: http://localhost:8080/h2-console (JDBC URL `jdbc:h2:mem:fina`, usuário `sa`, sem senha).
Para subir com o banco vazio: `./gradlew bootRun --args='--fina.seed.enabled=false'`.

## Endpoints

| Método | Caminho | O que faz |
|---|---|---|
| GET | `/api/transactions?month=2026-11` | Lançamentos do mês (padrão: mês atual) |
| POST | `/api/transactions` | Registra gasto ou entrada; parcela; 409 se parecer repetido |
| GET | `/api/summary?month=2026-11` | Entradas, saídas, saldo e gastos por categoria |
| GET | `/api/categories` | Categorias disponíveis |
| GET | `/api/goals` | Metas com plano mensal, semanal e diário |
| POST | `/api/goals` | Cria meta |
| POST | `/api/goals/{id}/deposits` | Deposita na meta |
| POST | `/api/receipts/read` | Lê um recibo (mock) e devolve sugestão, sem salvar |

Exemplo:

```bash
curl -s -X POST localhost:8080/api/transactions -H 'Content-Type: application/json' \
  -d '{"type":"EXPENSE","amount":1800.00,"date":"2026-11-27","description":"Tv 4k","installments":10}'
```

Se o lançamento parecer repetido, a resposta é `409` com o lançamento existente; reenvie com `"confirmDuplicate": true`.

## Estrutura

```
domain/        regras puras (Money, parcelas, metas, resumo, duplicidade, categorias)
application/   casos de uso + portas (interfaces)
adapter/       persistence (JPA/H2), web (REST), receipt (leitor mock), config (beans e dados mockados)
```
