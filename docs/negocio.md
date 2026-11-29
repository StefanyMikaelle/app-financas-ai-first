# Fina — Documentação de negócio

> Versão 0.1 · escopo: **backend v1 com dados mockados** (pasta `api/`).
> Itens marcados como *hipótese* ainda precisam ser validados com usuários.

## 1. Visão

Ser o jeito mais fácil de o brasileiro saber para onde vai o próprio dinheiro: **tirar foto, falar ou digitar, e o Fina
organiza o resto** — lançamentos, categorias, parcelas, metas e gráficos.

## 2. Problema

- Controlar gastos à mão dá trabalho: a maioria desiste da planilha em poucas semanas.
- Compras parceladas escondem o comprometimento real dos próximos meses.
- Metas de compra ("quero um notebook") ficam vagas: ninguém sabe quanto guardar por mês, semana ou dia.
- Lançamentos repetidos (o mesmo recibo digitado duas vezes) distorcem o saldo.

## 3. Público-alvo e personas

| Persona | Perfil | Dor principal | O que o Fina entrega |
|---|---|---|---|
| **Ana, 28, CLT** | Salário fixo, usa cartão para tudo | Não sabe quanto já gastou no mês | Resumo por categoria em tempo real |
| **Carlos, 35, autônomo** | Renda variável, muitos recibos em papel | Perde recibos e esquece lançamentos | Foto do recibo vira lançamento |
| **Júlia, 22, estudante** | Quer comprar um notebook | Não sabe quanto guardar | Meta com plano mensal, semanal e diário |

## 4. Proposta de valor

1. **AI First:** foto, voz ou texto viram lançamento preenchido; o usuário só confere.
2. **Confirmação antes de salvar:** a IA sugere, a pessoa decide. Nada entra no saldo sem confirmação.
3. **Dinheiro exato:** parcelas sempre somam o total, centavo por centavo.
4. **Metas concretas:** um número claro de quanto guardar por período.

## 5. Jornada do usuário

```
Capturar (foto/voz/texto) → IA sugere dados → Usuário confere/corrige → Lançamento salvo
        → Resumo do mês por categoria → Ajuste de hábitos → Depósito nas metas → Meta concluída
```

As telas desta jornada estão no Figma: https://www.figma.com/design/3Z9QBrc8uTm4ePGE9lMVEE

## 6. Escopo da v1 (este backend)

| Funcionalidade | v1 | Observação |
|---|---|---|
| Registrar gasto/entrada | ✅ | Com sugestão automática de categoria |
| Compras parceladas (até 72x) | ✅ | Uma transação por mês, centavos exatos |
| Alerta de lançamento repetido | ✅ | Usuário pode salvar mesmo assim |
| Resumo do mês por categoria | ✅ | Entradas, saídas, saldo e percentuais |
| Metas com plano de economia | ✅ | Mensal, semanal e diário |
| Depósitos em metas | ✅ | Progresso e conclusão |
| Leitura de recibo | ✅ *mock* | Leitor simulado; IA real na v2 |
| Dados de exemplo | ✅ | 3 meses de lançamentos e 2 metas |
| Login / multiusuário | ❌ | v2 |
| Voz e lista de compras | ❌ | v2 (já existem no protótipo) |
| IA real (OpenAI/Azure) | ❌ | v2, atrás da porta `ReceiptReader` |

## 7. Regras de negócio

| ID | Regra | Onde está no código | Cenário BDD |
|---|---|---|---|
| RN-01 | Todo lançamento tem valor maior que zero e descrição. | `Transaction` | `lancamentos.feature` |
| RN-02 | A categoria precisa combinar com o tipo (ex.: "Mercado" só para saídas). | `Transaction` | — (teste de integração) |
| RN-03 | Sem categoria informada, o sistema sugere pela descrição; sem correspondência, usa "Outros". | `CategorySuggester` | Esquema "categoria sugerida" |
| RN-04 | Compra parcelada gera uma transação por mês; os centavos que sobram vão para as primeiras parcelas. | `Money.splitInto`, `InstallmentPlanner` | "Compra parcelada…" |
| RN-05 | Parcela que cairia num dia inexistente vai para o último dia do mês (31/01 → 28/02). | `InstallmentPlanner` | — (teste unitário) |
| RN-06 | Entradas nunca são parceladas. Limite: 72 parcelas. | `InstallmentPlanner` | — (teste unitário) |
| RN-07 | Lançamento é suspeito de repetição quando tem mesmo tipo, mesmo valor (total ou da parcela), datas a até 3 dias e descrição semelhante. | `DuplicateDetector` | "Lançamento repetido…" |
| RN-08 | Repetição não bloqueia: o usuário confirma e salva mesmo assim. | `RegisterTransactionUseCase` | "Salvar mesmo assim…" |
| RN-09 | Leitura de recibo **nunca** salva automaticamente; devolve sugestão para confirmação. | `ReadReceiptUseCase` | `recibo.feature` |
| RN-10 | Meta exige nome, valor positivo e prazo futuro. | `Goal`, `CreateGoalUseCase` | — (teste de integração) |
| RN-11 | Plano de economia = valor restante ÷ períodos até o prazo, **arredondado para cima**. | `Goal.plan` | "Plano de economia…" |
| RN-12 | Meta atingida fica concluída e o plano passa a zero; meta vencida com saldo faltando fica atrasada. | `Goal.plan` | "Meta atingida…" |
| RN-13 | Resumo do mês ordena categorias da maior para a menor saída, com percentual sobre o total de saídas. | `MonthlySummaryCalculator` | `resumo.feature` |

## 8. Glossário

| Termo | Significado |
|---|---|
| Lançamento | Uma entrada (dinheiro que chega) ou saída (dinheiro que sai). |
| Parcela | Uma das partes mensais de uma compra parcelada. |
| Meta | Valor que a pessoa quer juntar até uma data. |
| Plano de economia | Quanto guardar por mês, semana e dia para cumprir a meta. |
| Sugestão | Dados preenchidos pela IA que ainda dependem de confirmação. |
| Dados mockados | Dados de exemplo carregados automaticamente para demonstração. |

## 9. Métricas de sucesso (*hipótese*)

| Métrica | Meta inicial |
|---|---|
| Lançamentos por usuário ativo por semana | ≥ 10 |
| % de lançamentos vindos de foto ou voz | ≥ 50% |
| % de sugestões da IA aceitas sem correção | ≥ 80% |
| Usuários com pelo menos 1 meta ativa | ≥ 40% |
| Retenção no 30º dia | ≥ 35% |

## 10. Modelo de negócio (*hipótese*)

- **Gratuito:** lançamentos manuais, resumo do mês, 1 meta, 20 leituras por IA/mês.
- **Premium (assinatura mensal):** leituras ilimitadas, metas ilimitadas, simulador de cortes, exportação.
- O custo variável principal é a chamada à IA por leitura; o limite do plano gratuito protege a margem.

## 11. Riscos e conformidade

| Risco | Mitigação |
|---|---|
| Fotos com CPF ou número de cartão (LGPD) | Mascarar dados antes de enviar à IA; provedor sem retenção (v2). |
| IA ler valor errado | Confirmação obrigatória antes de salvar (RN-09). |
| Custo de IA fora de controle | Limite de leituras por usuário e global (v2). |
| Dados de um usuário vistos por outro | Login e isolamento por usuário (v2). |

## 12. Roadmap

| Versão | Entrega |
|---|---|
| **v1 (atual)** | Backend com dados mockados, H2, regras de negócio e testes. |
| v2 | Login JWT, PostgreSQL, IA real para recibos, voz e lista de compras. |
| v3 | App Android publicado, notificações de metas, simulador de cortes, Open Finance. |
