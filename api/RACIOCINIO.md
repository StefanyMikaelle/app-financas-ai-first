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
