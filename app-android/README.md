# Fina Android (offline, sem IA)

App em Kotlin + Jetpack Compose que funciona sozinho no celular: os dados ficam num banco SQLite no próprio aparelho
(`fina.db`) e as regras de negócio da API v1 rodam dentro do app (`app/src/main/java/com/fina/app/domain`, copiadas de `../api`).
Não precisa de servidor, internet nem conta. Custo: R$ 0.

| Aba | O que faz |
|---|---|
| Início | Resumo do mês, despesas por categoria, entradas × despesas de 3 meses |
| Lançamentos | Lista por mês; novo lançamento com categoria sugerida, parcelas e aviso de repetido |
| Metas | Criar meta, ver plano de economia, depositar |

| Camada | Arquivos |
|---|---|
| Regras (iguais às da API) | `domain/` — `Money`, `Category`, `CategorySuggester`, `InstallmentPlanner`, `DuplicateDetector`, `Goal`, `MonthlySummary` |
| Casos de uso | `data/FinaService.kt` |
| Banco | `data/SqliteStorage.kt` (tabelas `transactions` e `goals`, valores em centavos) |
| Telas | `ui/screens/` |

Rodar: abra esta pasta no Android Studio e clique em Run. Testes: `./gradlew testDebugUnitTest`.
Instalar no celular: [`docs/app-offline.md`](../docs/app-offline.md).
