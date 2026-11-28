# App de Finanças AI First — Lista de Construção com GitHub Copilot

> **Nome provisório:** *Fina* — sua assistente financeira que lê, ouve e organiza.
> **Abordagem AI First:** a IA é a interface principal. O usuário *fotografa, fala ou envia uma imagem* e a IA classifica, lança, analisa e sugere. Formulários manuais são só um "plano B".

---

## 1. Princípios AI First do produto

1. **Captura sem digitação** — foto, voz ou imagem viram lançamentos automaticamente.
2. **IA propõe, usuário confirma** — toda extração mostra um cartão "Confirmar / Editar" com nível de confiança.
3. **Aprendizado contínuo** — cada correção do usuário vira regra (ex.: "Padaria Pão Quente" = *Alimentação*).
4. **Conversa como interface** — o usuário pode perguntar: *"Quanto gastei com mercado em outubro?"*.
5. **Proatividade** — a IA avisa: *"Você está 18% acima do orçamento de Lazer este mês."*
6. **Privacidade por padrão** — imagens criptografadas, dados sensíveis mascarados antes de ir ao modelo.

---

## 2. Lista de funcionalidades

### 2.1 Captura inteligente (entradas multimodais)
- [ ] **Foto da fatura do cartão** → extrai todos os itens (data, estabelecimento, valor, parcelas).
- [ ] **Foto do recibo / cupom fiscal / nota** → extrai total, itens, data, CNPJ e forma de pagamento.
- [ ] **Leitura de QR Code da NFC-e** → busca os itens oficiais da nota na SEFAZ.
- [ ] **Enviar imagem da galeria / print** (comprovante Pix, boleto, extrato).
- [ ] **Importar PDF** de fatura ou extrato bancário.
- [ ] **Falar um lançamento** → *"Gastei 45 reais no Uber ontem"* vira uma saída em *Transporte*.
- [ ] **Compartilhar para o app** (share sheet do celular) a partir do WhatsApp, e-mail ou banco.
- [ ] **Detecção de duplicidade** (mesmo recibo enviado duas vezes, ou recibo + fatura do mesmo gasto).

### 2.2 Lista de compras (falar, fotografar ou enviar imagem)
- [ ] **Ditar a lista** → *"arroz, 2 litros de leite, café e sabão em pó"* vira itens estruturados.
- [ ] **Foto da lista escrita à mão** → OCR de manuscrito transforma em itens.
- [ ] **Enviar imagem/print da lista** (ex.: lista recebida no WhatsApp).
- [ ] **Estimativa de custo da lista** com base no histórico de preços dos recibos do usuário.
- [ ] **Conciliação automática**: ao fotografar o recibo do mercado, a IA marca os itens comprados e compara o previsto × gasto.
- [ ] Itens não comprados voltam para a próxima lista.

### 2.3 Contabilidade automática (entradas e saídas)
- [ ] Lançamento automático de **entradas** (salário, Pix recebido, freelas) e **saídas**.
- [ ] **Categorização por IA** (Alimentação, Mercado, Transporte, Moradia, Saúde, Educação, Lazer, Assinaturas, Compras, Outros) + categorias personalizadas.
- [ ] **Regras aprendidas** com as correções do usuário.
- [ ] **Parcelamentos**: lança automaticamente as parcelas futuras.
- [ ] **Recorrências** detectadas pela IA (aluguel, streaming, academia).
- [ ] Múltiplas contas e cartões, com saldo por conta.
- [ ] Anexo da imagem original em cada lançamento (comprovante sempre à mão).

### 2.4 Metas de objetivos (o que eu quero comprar)
- [ ] Criar meta por voz ou texto: *"Quero comprar um notebook de 5 mil até julho"*.
- [ ] A IA calcula **quanto economizar por mês / semana / dia** até a data.
- [ ] **Simulação de cenários**: *"E se eu cortar 30% do delivery?"* → nova data de conquista.
- [ ] Sugestões de cortes baseadas nos gastos reais (ex.: assinaturas pouco usadas).
- [ ] Barra de progresso, marcos (25%, 50%, 75%) e notificações motivacionais.
- [ ] Opção de considerar rendimento (ex.: % do CDI) no cálculo.

### 2.5 Gráficos e relatórios
- [ ] **Gráfico de pizza/rosca de gastos por categoria** no mês.
- [ ] **Barras de entradas × saídas** por mês.
- [ ] **Linha de evolução do saldo** e do progresso das metas.
- [ ] Top estabelecimentos e top itens mais comprados.
- [ ] Orçamento por categoria com alerta de estouro.
- [ ] **Resumo mensal em linguagem natural** gerado pela IA.
- [ ] Exportar relatório em PDF / CSV.

### 2.6 Assistente conversacional (chat + voz)
- [ ] Perguntas livres: *"Quanto gastei com iFood este ano?"*, *"Consigo comprar a TV em março?"*.
- [ ] Respostas com mini-gráficos dentro do chat.
- [ ] Comandos: *"Cria uma meta de viagem de 8 mil para dezembro"*.
- [ ] Modo voz completo (falar e ouvir a resposta).

### 2.7 Segurança e conta
- [ ] Login (e-mail, Google, Apple) + biometria para abrir o app.
- [ ] Criptografia dos dados e das imagens.
- [ ] Mascaramento de dados sensíveis (número do cartão, CPF) antes de enviar à IA.
- [ ] Conformidade com a **LGPD** (exportar e excluir todos os dados).
- [ ] Backup em nuvem.

---

## 3. Arquitetura sugerida

| Camada | Tecnologia sugerida |
|---|---|
| App mobile | React Native + Expo (TypeScript) |
| Câmera / galeria / áudio | `expo-camera`, `expo-image-picker`, `expo-av` |
| Gráficos | `victory-native` ou `react-native-gifted-charts` |
| Backend / banco | Supabase (Postgres + Auth + Storage) ou Node.js + PostgreSQL |
| OCR de recibos e faturas | Azure AI Document Intelligence (modelo *Receipt* / *Invoice*) |
| Visão + entendimento | GPT-4o (Azure OpenAI) — lê imagem, manuscrito e estrutura em JSON |
| Voz → texto | Azure AI Speech ou Whisper |
| Assistente conversacional | Azure OpenAI com *function calling* sobre os dados do usuário |
| Desenvolvimento | **GitHub Copilot** (Chat, Edits e Agent Mode no VS Code) |

**Fluxo da captura:**
`Foto/Voz/Imagem → Upload (Storage) → OCR/Speech → LLM estrutura JSON → Validação (schema) → Cartão "Confirmar" → Lançamento salvo → Atualiza gráficos e metas`

---

## 4. Modelo de dados (resumo)

- **users** (id, nome, moeda, renda_mensal)
- **accounts** (id, user_id, tipo: conta/cartão, nome, saldo)
- **categories** (id, user_id, nome, ícone, orçamento_mensal)
- **transactions** (id, user_id, account_id, category_id, tipo: entrada/saída, valor, data, descrição, estabelecimento, parcela_atual, total_parcelas, origem: foto/voz/imagem/manual, attachment_id, confiança_ia)
- **attachments** (id, user_id, url, tipo, texto_extraído, json_extraído)
- **goals** (id, user_id, nome, valor_alvo, valor_atual, data_alvo, aporte_sugerido)
- **shopping_lists** (id, user_id, nome, status) e **shopping_items** (id, list_id, nome, quantidade, preço_estimado, comprado)
- **category_rules** (id, user_id, padrão_texto, category_id) — regras aprendidas

---

## 5. Prompts prontos para o GitHub Copilot

> Use no **Copilot Chat → Agent Mode** do VS Code, um por vez, revisando o código gerado antes de seguir.

### 5.1 Arquivo de instruções do projeto
Crie `.github/copilot-instructions.md` com:
```markdown
Este é um app de finanças pessoais AI First em React Native + Expo + TypeScript, com backend Supabase.
- Idioma da interface: português do Brasil; moeda padrão BRL (R$).
- Toda extração por IA deve retornar JSON validado com zod e exibir tela de confirmação.
- Nunca enviar número completo de cartão ou CPF para APIs de IA: mascarar antes.
- Chaves de API ficam apenas no backend (Supabase Edge Functions), nunca no app.
- Use componentes funcionais, hooks e testes com Jest + Testing Library.
```

### 5.2 Prompts por etapa
1. **Setup**
   > "Crie um projeto Expo com TypeScript, expo-router, Supabase client e navegação em abas: Início, Lançamentos, Metas, Lista de Compras e Assistente."
2. **Banco de dados**
   > "Gere as migrations SQL do Supabase para as tabelas users, accounts, categories, transactions, attachments, goals, shopping_lists, shopping_items e category_rules, com RLS para que cada usuário só veja seus dados."
3. **Captura por foto**
   > "Crie a tela Capturar com câmera e galeria. Ao tirar a foto, faça upload para o Supabase Storage e chame a Edge Function `extract-receipt`."
4. **Extração com IA**
   > "Crie a Edge Function `extract-receipt` que recebe a URL da imagem, chama o Azure Document Intelligence (prebuilt-receipt) e depois o GPT-4o para retornar JSON no formato {tipo, valor, data, estabelecimento, itens[], categoria_sugerida, parcelas, confiança}. Valide com zod."
5. **Fatura de cartão**
   > "Crie a Edge Function `extract-invoice` que lê uma fatura (foto ou PDF) e retorna uma lista de transações, detectando parcelas no formato 'PARC 03/10'."
6. **Tela de confirmação**
   > "Crie o componente ConfirmTransactionCard que mostra os dados extraídos, permite editar valor, data e categoria, e salva. Se o usuário mudar a categoria, crie uma regra em category_rules."
7. **Lançamento por voz**
   > "Adicione um botão de microfone que grava áudio, envia para a Edge Function `voice-to-transaction`, transcreve com Azure Speech e converte frases como 'gastei 45 no Uber ontem' em transação."
8. **Lista de compras multimodal**
   > "Crie a tela Lista de Compras com três entradas: ditar, fotografar lista manuscrita e enviar imagem. Use a Edge Function `parse-shopping-list` com GPT-4o para retornar itens {nome, quantidade, unidade} e estimar o preço com base no histórico de attachments."
9. **Conciliação lista × recibo**
   > "Ao salvar um recibo de mercado, compare seus itens com a lista de compras ativa usando correspondência aproximada e marque os itens comprados; mostre previsto × gasto."
10. **Metas**
    > "Crie a tela Metas. Ao criar uma meta (nome, valor, data), calcule o aporte mensal, semanal e diário necessário. Adicione um simulador 'E se eu reduzir X% em uma categoria?' que recalcula a data de conquista."
11. **Gráficos**
    > "Crie o Dashboard com: gráfico de rosca de gastos por categoria no mês, barras de entradas × saídas dos últimos 6 meses e linha de saldo. Use react-native-gifted-charts e filtros por mês."
12. **Assistente**
    > "Crie a tela Assistente com chat. A Edge Function `assistant` usa Azure OpenAI com function calling (get_spending_by_category, get_balance, create_goal, simulate_goal) e responde em português."
13. **Insights proativos**
    > "Crie um job diário que verifica orçamentos estourados, assinaturas recorrentes e progresso das metas, e envia push notifications com expo-notifications."
14. **Segurança e LGPD**
    > "Adicione bloqueio por biometria com expo-local-authentication, função de mascarar números de cartão/CPF antes das chamadas de IA e telas para exportar e excluir todos os dados do usuário."
15. **Testes**
    > "Escreva testes Jest para o cálculo de metas, o parser de parcelas e a validação zod das respostas da IA, incluindo casos de JSON inválido."

---

## 6. Roadmap

| Fase | Entregas |
|---|---|
| **MVP (semanas 1–4)** | Login, foto de recibo → lançamento, confirmação, categorias, gráfico por categoria, entradas/saídas manuais |
| **V1 (semanas 5–8)** | Fatura de cartão com parcelas, voz, metas com cálculo de economia, lista de compras multimodal |
| **V2 (semanas 9–12)** | Assistente conversacional, insights proativos, conciliação lista × recibo, NFC-e via QR Code, exportação PDF |
| **Futuro** | Open Finance (conexão com bancos), modo família/compartilhado, widget na tela inicial |

---

## 7. Métricas de sucesso
- % de lançamentos criados sem digitação (meta: > 80%).
- Precisão da extração e da categorização (meta: > 90% sem correção).
- Tempo da foto ao lançamento salvo (meta: < 10 s).
- % de usuários com meta ativa e % de metas concluídas.
- Retenção em 30 dias.
