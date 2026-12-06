# Fina no celular, sem IA e sem servidor

Esta versão do app guarda tudo num banco SQLite dentro do celular. Não usa a API, internet, IA nem Google Play. Custo: R$ 0.

## O que tem

- **Início:** escolha **Mês** ou **Ano**.
  - Mês: entradas, despesas e saldo, despesas por categoria e entradas × despesas dos últimos 3 meses.
  - Ano: totais do ano, despesas por categoria no ano, gráfico de entradas × despesas dos 12 meses e as despesas mês a mês.
- **Lançamentos:** lista por mês e novo lançamento com:
  - categoria sugerida pela descrição (palavras-chave, por exemplo "pizza" → Alimentação, "uber" → Transporte);
  - parcelas de 1 a 72 (uma por mês, centavos que sobram vão para as primeiras);
  - aviso de lançamento repetido (mesmo tipo, valor e descrição parecida em até 3 dias), com opção de salvar assim mesmo;
  - data escolhida num calendário (toque no campo Data).
- **Editar ou excluir lançamento:** toque no lançamento na lista. Dá para mudar tipo, valor, descrição, data e categoria, ou excluir (com confirmação).
  - Numa compra parcelada, a edição vale só para a parcela tocada. Ao excluir, o app pergunta: **Só esta parcela** ou **Excluir todas as parcelas**.
- **Metas:** criar meta com valor e prazo (calendário), ver quanto guardar por mês/semana/dia e depositar.
  - **Editar** muda nome, valor da meta, valor já guardado e prazo. O prazo novo precisa ser uma data futura; se o prazo não mudar, uma meta vencida ainda pode ser editada.
  - **Excluir** apaga a meta e o valor guardado nela (com confirmação).

Saiu a aba Recibo (era a leitura simulada da IA). O app começa vazio.

## Instalar no celular

### Opção 1: pelo Android Studio (cabo USB)

1. No celular: Configurações → Sobre o telefone → toque 7 vezes em **Número da versão** para liberar as Opções do desenvolvedor.
2. Configurações → Sistema → Opções do desenvolvedor → ative **Depuração USB**.
3. Ligue o celular no PC pelo cabo e aceite "Permitir depuração USB".
4. No Android Studio, abra a pasta `app-android/`, escolha o celular na lista de dispositivos e clique em **Run ▶**.

### Opção 2: copiando o APK

1. Gere o APK: no Android Studio, Build → Build App Bundle(s) / APK(s) → Build APK(s).
   Pelo terminal (Git Bash): `cd app-android && ./gradlew assembleDebug`.
   O arquivo fica em `app-android/app/build/outputs/apk/debug/app-debug.apk`.
2. Passe o `app-debug.apk` para o celular (cabo, Google Drive, WhatsApp para você mesma etc.).
3. No celular, abra o arquivo. Se pedir, permita "Instalar apps desconhecidos" para o app que abriu o arquivo.
4. O Play Protect pode avisar que o app é desconhecido: toque em "Instalar mesmo assim".

Se uma versão anterior da Fina estiver instalada com outra assinatura (por exemplo, gerada em outro computador), desinstale-a antes.

## Onde ficam os dados

- No arquivo `fina.db`, dentro da área privada do app no celular.
- Fechar o app ou reiniciar o celular não apaga nada.
- **Desinstalar o app apaga os dados.** Para atualizar, instale o APK novo por cima, sem desinstalar.
- O backup automático do Android (Configurações → Google → Backup) inclui o banco do app no seu Google Drive.

## Testes automatizados

```
cd app-android
./gradlew testDebugUnitTest
```

| Classe | O que confere |
|---|---|
| `MoneyTest` | Arredondamento e divisão de valores em centavos |
| `InstallmentPlannerTest` | Parcelas mensais, centavos nas primeiras, mês curto, limite de 72 |
| `RulesTest` | Sugestão de categoria, lançamento repetido e resumo do mês |
| `GoalTest` | Plano de economia, meta concluída, meta atrasada, depósito inválido |
| `FinaServiceTest` | Casos de uso sobre o banco: salvar, repetido, parcelas, validações, metas |
| `FinaServiceEditTest` | Editar lançamento (recalcula resumo e categoria), excluir uma parcela ou a compra toda, resumo anual, editar e excluir meta |
| `FormatTest` | Leitura de valores digitados ("45,90", "1.500,90"; recusa "1,234") |

## Teste manual rápido

1. Lançamentos → **+ Novo lançamento** → Valor `900`, Descrição `Celular novo`, Parcelas `3` → Salvar.
   Aparece "Celular novo — Compras · parcela 1/3 — R$ 300,00"; nos dois meses seguintes aparecem 2/3 e 3/3.
2. Novo lançamento: `45,90`, `Pizza no sábado`, categoria "Sugerir automaticamente" → fica em Alimentação.
3. Repita o mesmo lançamento → aparece o aviso de repetido.
4. Início → o resumo mostra as despesas e o gráfico por categoria.
5. Metas → crie "Viagem", `2400`, prazo daqui a um ano → deposite `200` → o progresso vai para 8%.
6. Lançamentos → toque em "Pizza no sábado" → mude o valor para `50` → Salvar. O resumo do Início muda junto.
7. Toque na parcela 2/3 do celular → Excluir → **Só esta parcela**. Depois, na 1/3 → Excluir → **Excluir todas as 3 parcelas**.
8. Início → **Ano** → aparecem os totais do ano e as despesas mês a mês.
9. Metas → **Editar** a Viagem (nome, valor, prazo pelo calendário) → depois **Excluir**.
10. Ative o modo avião, feche o app e abra de novo → tudo continua lá.

## E a API?

A pasta `api/` continua no repositório para uma futura versão online (login, sincronização, IA). O app não a usa.
