# Raciocínio passo a passo — Fina API v1 (dados mockados)

Este arquivo explica **por que** cada etapa foi feita do jeito que foi. Cada etapa corresponde a um commit, então dá para
acompanhar com `git log --reverse -- api/` e abrir o diff de cada passo.

## Etapa 1 — Esqueleto do projeto

**Objetivo:** ter um projeto que compila antes de escrever qualquer regra.

- **Kotlin + Spring Boot 4 + Java 17:** Kotlin deixa o domínio enxuto (data classes, null-safety) e o Spring Boot dá web,
  JPA e validação prontos.
- **H2 em memória** (`jdbc:h2:mem:fina`): o banco nasce e morre com a aplicação. Para uma v1 com dados mockados isso é
  ideal: toda execução começa do mesmo estado, sem instalar nada. O console fica em `/h2-console`.
- **`ddl-auto: create-drop`:** o Hibernate cria as tabelas a partir das entidades. Em produção trocaríamos por migrações
  (Flyway), mas aqui seria peso sem benefício.
- **`open-in-view: false`:** evita consultas escondidas durante a serialização do JSON; cada caso de uso carrega o que precisa.
- **Dependências de teste já declaradas:** JUnit 5, MockK (mocks idiomáticos em Kotlin) e Cucumber (BDD). Declarar logo no
  início força a pensar em testes desde o primeiro passo.
- **`fina.seed.enabled`:** uma chave para ligar/desligar os dados mockados. Os testes de integração a desligam para controlar
  o próprio cenário.

## Etapa 2 — Domínio puro (o coração do negócio)

**Objetivo:** escrever as regras financeiras sem nenhuma dependência de Spring, banco ou HTTP.

Comecei pelo domínio porque é onde mora o valor do produto e porque, sem framework, ele é testado em milissegundos.

- **`Money` em centavos (`Long`):** `Double` erra em contas de dinheiro (`0.1 + 0.2 != 0.3`). Guardar centavos inteiros
  elimina o problema. É uma `value class`, então não custa nada em memória e impede misturar "valor" com "número qualquer".
- **`splitInto`:** R$ 100,00 em 3 vezes vira 33,34 + 33,33 + 33,33. A soma das parcelas sempre bate com o total;
  os centavos que sobram vão para as primeiras parcelas, como fazem as lojas.
- **`divideRoundingUp`:** no plano de metas arredondo para cima. Se arredondasse para baixo, quem seguisse o plano
  chegaria ao prazo faltando centavos.
- **Entidades validam a si mesmas (`init { require(...) }`):** é impossível criar um `Transaction` com valor zero ou uma
  categoria de entrada num gasto. O erro aparece na origem, não três camadas depois.
- **`Goal` imutável:** `deposit` devolve uma nova meta. Sem estado mutável compartilhado, as regras ficam previsíveis.
- **Uma classe por regra (S do SOLID):** `CategorySuggester` (texto → categoria), `InstallmentPlanner` (lançamento →
  parcelas), `DuplicateDetector` (é repetido?), `MonthlySummaryCalculator` (fechamento do mês). Cada uma tem um único
  motivo para mudar.
- **Aberto/fechado (O do SOLID):** para criar uma categoria nova basta adicionar uma linha no `enum Category` com as
  palavras-chave; o `CategorySuggester` não muda.
- **Casos de borda testados:** parcela que começa no dia 31 cai em 28/02; entrada nunca é parcelada; mais de 72 parcelas
  é recusado; meta vencida com saldo faltando fica "atrasada".

Testes desta etapa: `MoneyTest`, `InstallmentPlannerTest`, `GoalTest`, `RulesTest` (JUnit 5, sem Spring).

## Etapa 3 — Casos de uso e portas (arquitetura hexagonal)

**Objetivo:** orquestrar as regras do domínio para cada ação do usuário, ainda sem Spring.

- **Um caso de uso por ação (S):** `RegisterTransactionUseCase`, `ListTransactionsUseCase`, `MonthlySummaryUseCase`,
  `CreateGoalUseCase`, `DepositToGoalUseCase`, `ListGoalsUseCase`, `ReadReceiptUseCase`. Um controller nunca tem regra.
- **Portas (D):** os casos de uso dependem das interfaces `TransactionRepository`, `GoalRepository` e `ReceiptReader`,
  não do JPA nem de um provedor de IA. Quem implementa é a camada de adaptadores (etapa 4).
- **Interfaces pequenas (I):** cada porta tem só os métodos que algum caso de uso usa. `ReceiptReader` tem um método só.
- **Substituição (L):** qualquer implementação de `ReceiptReader` (mock, OpenAI, Azure) funciona no lugar da outra, porque o
  contrato é só "conteúdo → leitura". Os testes provam isso passando um lambda.
- **Resultado selado em vez de exceção:** registrar pode dar `Saved` ou `DuplicateSuspected`. Repetição não é erro; é uma
  pergunta ao usuário ("salvar mesmo assim?"). O `when` do Kotlin obriga o controller a tratar os dois casos.
- **Confirmação antes de salvar:** `ReadReceiptUseCase` só devolve sugestão; nada vai para o banco sem o usuário confirmar.
  É uma regra de produto que ficou explícita no código e num teste.
- **`Clock` injetado:** "hoje" vem de fora. Assim os testes fixam a data e o plano de metas é determinístico.

Testes desta etapa: `RegisterTransactionUseCaseTest`, `GoalUseCasesTest`, `ReadReceiptUseCaseTest` (MockK, sem Spring).
Os nomes seguem o formato **dado / quando / então**, preparando o terreno para o BDD.

## Etapa 4 — Adaptadores: banco H2, API REST e dados mockados

**Objetivo:** ligar o núcleo ao mundo real (HTTP e banco) sem deixar o framework vazar para dentro dele.

- **Entidades JPA separadas do domínio:** `TransactionEntity` e `GoalEntity` vivem em `adapter/persistence` e são
  convertidas por funções `toDomain()` / `toEntity()`. O domínio continua sem `@Entity` e pode mudar sem migrar tabela.
- **Valores em centavos no banco (`amount_cents`):** o mesmo raciocínio do `Money`, sem arredondamento no meio do caminho.
- **`UseCaseConfig` monta tudo:** os casos de uso e as regras não têm anotações Spring. Um único arquivo de configuração cria
  os beans. Se um dia trocarmos de framework, só esse arquivo e os adaptadores mudam.
- **`MockReceiptReader`:** a "IA" desta versão. O mesmo conteúdo devolve sempre o mesmo recibo de exemplo (determinístico
  para testes e demonstrações). Trocar por OpenAI/Azure é criar outro `ReceiptReader` — nenhum caso de uso muda (O e L).
- **`MockDataSeeder`:** cria 3 meses de lançamentos (salário, aluguel, mercado, restaurante, transporte, assinatura), uma TV
  em 10 parcelas e 2 metas, sempre relativos à data de hoje. Assim o painel nunca fica vazio na demonstração.
- **Controllers finos:** só convertem JSON ↔ comando e escolhem o status HTTP. Repetição suspeita vira **409 Conflict**
  com o lançamento existente; o cliente reenvia com `confirmDuplicate=true`.
- **Erros padronizados (RFC 9457 / `ProblemDetail`):** 400 para formato inválido, 422 para regra de negócio quebrada,
  404 para recurso inexistente. Mensagens em português, vindas das próprias regras do domínio.
- **Validação em duas camadas:** Bean Validation (`@DecimalMin`, `@Size`, `@Max(72)`) barra lixo na porta de entrada; as
  regras de negócio continuam no domínio, que é a fonte da verdade.

Testes desta etapa (integração, aplicação inteira com H2): `TransactionApiIT`, `GoalAndReceiptApiIT`, `MockDataSeederIT`.
Eles não usam mocks: passam por HTTP, controller, caso de uso, JPA e banco.

## Etapa 5 — BDD com Cucumber em português

**Objetivo:** descrever o comportamento do produto numa linguagem que a pessoa de negócio lê e valida.

- **Arquivos `.feature` com `# language: pt`:** `Funcionalidade`, `Cenário`, `Dado`, `Quando`, `Então`. Cada um começa com
  a história de usuário ("Como… Quero… Para…").
- **Os cenários são a especificação viva:** se uma regra muda (ex.: limite de 3 dias para repetição), o cenário quebra e
  mostra, em português, qual comportamento deixou de valer.
- **`Esquema do Cenário` + `Exemplos`:** uma única descrição testa várias categorias sugeridas, como uma tabela de regras.
- **Passos chamam a API de verdade (MockMvc):** o BDD valida a jornada de ponta a ponta; regras isoladas já são cobertas
  pelos testes unitários. Cada nível de teste tem um papel:

| Nível | Onde | Velocidade | O que garante |
|---|---|---|---|
| Unitário (domínio) | `domain/*Test` | milissegundos | regras financeiras e casos de borda |
| Unitário (casos de uso) | `application/*Test` | milissegundos | orquestração, com portas mockadas (MockK) |
| Integração | `integration/*IT` | segundos | HTTP + JPA + H2 + status e erros |
| BDD (aceitação) | `resources/features/*.feature` | segundos | comportamento descrito pelo negócio |

- **Suite JUnit Platform (`CucumberSuite`):** os cenários rodam no mesmo `./gradlew test`, sem comando extra. O relatório
  HTML sai em `build/reports/cucumber.html`.

Total: 22 testes unitários, 10 de integração e 12 cenários BDD.
