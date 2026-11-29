"""Gera docs/slides/Fina-apresentacao.pptx. Uso: pip install python-pptx && python3 gerar_slides.py"""
from pathlib import Path

from pptx import Presentation
from pptx.dml.color import RGBColor
from pptx.enum.shapes import MSO_SHAPE
from pptx.enum.text import PP_ALIGN
from pptx.util import Inches, Pt

HERE = Path(__file__).parent
PRIMARY, SECONDARY, BG, INK, MUTED = "4F46E5", "0EA5E9", "F8FAFC", "0F172A", "64748B"
GREEN, RED, AMBER, WHITE = "16A34A", "DC2626", "B45309", "FFFFFF"

prs = Presentation()
prs.slide_width, prs.slide_height = Inches(13.333), Inches(7.5)
BLANK = prs.slide_layouts[6]


def rgb(h):
    return RGBColor.from_string(h)


def box(slide, x, y, w, h, fill=WHITE, line=None, shape=MSO_SHAPE.ROUNDED_RECTANGLE):
    s = slide.shapes.add_shape(shape, Inches(x), Inches(y), Inches(w), Inches(h))
    s.fill.solid()
    s.fill.fore_color.rgb = rgb(fill)
    if line:
        s.line.color.rgb = rgb(line)
    else:
        s.line.fill.background()
    s.shadow.inherit = False
    if shape == MSO_SHAPE.ROUNDED_RECTANGLE:
        s.adjustments[0] = 0.08
    return s


def text(slide, x, y, w, h, content, size=18, color=INK, bold=False, align=PP_ALIGN.LEFT):
    tb = slide.shapes.add_textbox(Inches(x), Inches(y), Inches(w), Inches(h))
    tf = tb.text_frame
    tf.word_wrap = True
    lines = content if isinstance(content, list) else [content]
    for i, line in enumerate(lines):
        p = tf.paragraphs[0] if i == 0 else tf.add_paragraph()
        p.alignment = align
        p.space_after = Pt(6)
        r = p.add_run()
        r.text = line
        r.font.size = Pt(size)
        r.font.bold = bold
        r.font.color.rgb = rgb(color)
        r.font.name = "Calibri"
    return tb


def new_slide(title, kicker=None):
    s = prs.slides.add_slide(BLANK)
    s.background.fill.solid()
    s.background.fill.fore_color.rgb = rgb(BG)
    box(s, 0, 0, 13.333, 0.12, PRIMARY, shape=MSO_SHAPE.RECTANGLE)
    if kicker:
        text(s, 0.7, 0.45, 12, 0.4, kicker.upper(), 13, PRIMARY, True)
    text(s, 0.7, 0.75, 12, 0.9, title, 34, INK, True)
    text(s, 11.6, 6.95, 1.5, 0.4, f"{len(prs.slides)}", 12, MUTED, align=PP_ALIGN.RIGHT)
    return s


def card(s, x, y, w, h, title, body, accent=PRIMARY, size=15):
    box(s, x, y, w, h, WHITE, "E2E8F0")
    box(s, x, y, 0.09, h, accent, shape=MSO_SHAPE.RECTANGLE)
    text(s, x + 0.3, y + 0.2, w - 0.5, 0.9, title, 19, INK, True)
    two_lines = len(title) > (w - 0.5) * 5.5
    body_y = y + (1.2 if two_lines else 0.8)
    text(s, x + 0.3, body_y, w - 0.5, h - (body_y - y) - 0.1, body, size, MUTED)


def screen(s, name, x, y, h):
    s.shapes.add_picture(str(HERE / "telas" / name), Inches(x), Inches(y), height=Inches(h))


# 1. Capa
s = prs.slides.add_slide(BLANK)
s.background.fill.solid()
s.background.fill.fore_color.rgb = rgb(PRIMARY)
text(s, 0.9, 2.0, 7.5, 1.2, "Fina", 72, WHITE, True)
text(s, 0.9, 3.25, 7.2, 1.4, "Finanças pessoais AI First: tire foto, fale ou digite — o Fina organiza o resto.", 26, WHITE)
text(s, 0.9, 5.3, 7, 0.5, "Apresentação do produto · Backend v1 com dados mockados", 16, "C7D2FE")
screen(s, "03-painel.png", 9.3, 0.6, 6.3)

# 2. Problema
s = new_slide("Controlar dinheiro dá trabalho demais", "O problema")
for i, (t, b) in enumerate([
    ("Planilha cansa", "Digitar cada gasto à mão faz a maioria desistir em poucas semanas."),
    ("Parcelas escondidas", "Compras parceladas comprometem meses futuros sem ninguém perceber."),
    ("Metas vagas", "\"Quero um notebook\" vira um sonho sem número: quanto guardar por mês?"),
    ("Saldo distorcido", "O mesmo recibo lançado duas vezes engana o controle."),
]):
    card(s, 0.7 + i * 3.05, 2.1, 2.85, 3.6, t, b, [PRIMARY, AMBER, SECONDARY, RED][i], 16)

# 3. Solução
s = new_slide("Capturar → conferir → pronto", "A solução")
steps = [("1. Capturar", "Foto do recibo ou fatura, voz ou texto.", SECONDARY),
         ("2. IA sugere", "Valor, data, loja, itens, parcelas e categoria.", PRIMARY),
         ("3. Você confere", "Nada é salvo sem a sua confirmação.", AMBER),
         ("4. Fina organiza", "Resumo por categoria, metas e alertas.", GREEN)]
for i, (t, b, c) in enumerate(steps):
    y = 1.9 + i * 1.2
    box(s, 0.7, y, 7.3, 1.0, WHITE, "E2E8F0")
    box(s, 0.7, y, 0.09, 1.0, c, shape=MSO_SHAPE.RECTANGLE)
    text(s, 1.0, y + 0.25, 2.9, 0.5, t, 19, INK, True)
    text(s, 3.9, y + 0.28, 4.0, 0.5, b, 15, MUTED)
screen(s, "06-capturar.png", 8.4, 1.6, 5.2)
screen(s, "08-confirmar.png", 10.85, 1.6, 5.2)

# 4. Personas
s = new_slide("Para quem é o Fina", "Público")
for i, (t, b) in enumerate([
    ("Ana, 28 · CLT", "Usa cartão para tudo e não sabe quanto já gastou no mês.\n→ Resumo por categoria em tempo real."),
    ("Carlos, 35 · autônomo", "Renda variável e muitos recibos em papel.\n→ Foto do recibo vira lançamento."),
    ("Júlia, 22 · estudante", "Quer comprar um notebook.\n→ Meta com plano mensal, semanal e diário."),
]):
    card(s, 0.7 + i * 4.05, 2.1, 3.8, 3.4, t, b, [PRIMARY, SECONDARY, GREEN][i], 17)

# 5. Jornada
s = new_slide("A jornada em telas", "Produto")
for i, (name, label) in enumerate([("01-login.png", "Entrar"), ("03-painel.png", "Painel"), ("06-capturar.png", "Capturar"),
                                   ("09-voz-parcelas.png", "Voz + parcelas"), ("10-metas.png", "Metas"), ("12-compras.png", "Compras")]):
    screen(s, name, 0.7 + i * 2.05, 1.75, 4.6)
    text(s, 0.7 + i * 2.05, 6.4, 1.9, 0.4, label, 14, MUTED, True, PP_ALIGN.CENTER)

# 6. Escopo v1
s = new_slide("O que a v1 do backend entrega", "Escopo")
feats = ["Lançamentos de entradas e saídas", "Categoria sugerida pela descrição", "Parcelas mensais (até 72x)",
         "Alerta de lançamento repetido", "Resumo do mês por categoria", "Metas com plano mensal/semanal/diário",
         "Depósitos e progresso das metas", "Leitura de recibo simulada (mock)", "3 meses de dados de exemplo"]
for i, f in enumerate(feats):
    r, c = divmod(i, 3)
    box(s, 0.7 + c * 4.05, 2.0 + r * 1.35, 3.8, 1.1, WHITE, "E2E8F0")
    text(s, 0.95 + c * 4.05, 2.3 + r * 1.35, 3.4, 0.6, "✓  " + f, 17, INK)
text(s, 0.7, 6.25, 12, 0.5, "Fica para a v2: login, PostgreSQL, IA real, voz e lista de compras.", 15, MUTED)

# 7. Regras que geram confiança
s = new_slide("Regras que geram confiança", "Negócio")
card(s, 0.7, 2.0, 3.8, 3.8, "Centavos exatos",
     "R$ 100,00 em 3x = 33,34 + 33,33 + 33,33.\nAs parcelas sempre somam o total.", GREEN, 17)
card(s, 4.75, 2.0, 3.8, 3.8, "Confirmação primeiro",
     "A IA sugere; a pessoa decide.\nLeitura de recibo nunca salva sozinha.", AMBER, 17)
card(s, 8.8, 2.0, 3.8, 3.8, "Metas sem surpresa",
     "Plano arredondado para cima: quem segue o plano chega ao valor no prazo.", PRIMARY, 17)

# 8. Arquitetura
s = new_slide("Arquitetura hexagonal + SOLID", "Tecnologia")
layers = [("Adaptadores", "REST (Spring MVC) · JPA/H2 · Leitor de recibo mock · Dados mockados", SECONDARY, 0.7, 12.0),
          ("Casos de uso", "Registrar · Listar · Resumo · Criar meta · Depositar · Ler recibo", PRIMARY, 1.7, 10.0),
          ("Domínio", "Money · Parcelas · Metas · Duplicidade · Categorias", INK, 2.7, 8.0)]
for i, (t, b, c, x, w) in enumerate(layers):
    y = 1.85 + i * 1.35
    box(s, x, y, w, 1.15, c)
    text(s, x + 0.3, y + 0.12, 3, 0.5, t, 19, WHITE, True)
    text(s, x + 0.3, y + 0.58, w - 0.6, 0.5, b, 14, "E0E7FF")
text(s, 0.7, 6.0, 12, 1.0, ["Kotlin · Spring Boot 4 · H2 em memória · Java 17",
                            "O domínio não conhece Spring nem banco: trocar o mock por IA real muda só um adaptador."], 15, MUTED)

# 9. Qualidade
s = new_slide("Qualidade: 44 verificações automáticas", "Testes")
for i, (n, t, b, c) in enumerate([("22", "Unitários", "Regras do domínio e casos de uso (JUnit 5 + MockK)", PRIMARY),
                                  ("10", "Integração", "HTTP + JPA + H2, status e erros (MockMvc)", SECONDARY),
                                  ("12", "Cenários BDD", "Cucumber em português: Dado / Quando / Então", GREEN)]):
    box(s, 0.7 + i * 4.05, 2.0, 3.8, 2.6, WHITE, "E2E8F0")
    text(s, 0.95 + i * 4.05, 2.15, 3.4, 1.0, n, 54, c, True)
    text(s, 0.95 + i * 4.05, 3.2, 3.4, 0.5, t, 20, INK, True)
    text(s, 0.95 + i * 4.05, 3.7, 3.4, 0.9, b, 14, MUTED)
box(s, 0.7, 4.95, 11.9, 1.7, "EEF2FF")
text(s, 1.0, 5.1, 11.4, 1.5, ["Cenário: Lançamento repetido pede confirmação antes de salvar",
                              "  Dado que já registrei um gasto de \"187,40\" com a descrição \"Supermercado Bom Preço\"",
                              "  Quando eu registro um gasto de \"187,40\" com a descrição \"Supermercado Bom Preço\"",
                              "  Então o app avisa que o lançamento parece repetido"], 13, INK)

# 10. Demo
s = new_slide("Demonstração da API", "Demo")
rows = [("GET", "/api/summary", "Entradas, saídas, saldo e gastos por categoria"),
        ("POST", "/api/transactions", "Registra gasto/entrada; parcela; 409 se repetido"),
        ("GET", "/api/transactions", "Lançamentos do mês"),
        ("GET / POST", "/api/goals", "Metas com plano de economia"),
        ("POST", "/api/goals/{id}/deposits", "Depósito na meta"),
        ("POST", "/api/receipts/read", "Leitura de recibo (mock), sem salvar")]
for i, (m, p, d) in enumerate(rows):
    y = 1.9 + i * 0.68
    box(s, 0.7, y, 1.5, 0.52, PRIMARY if m != "GET" else SECONDARY)
    text(s, 0.7, y + 0.08, 1.5, 0.4, m, 13, WHITE, True, PP_ALIGN.CENTER)
    text(s, 2.4, y + 0.06, 4.2, 0.45, p, 16, INK, True)
    text(s, 6.6, y + 0.08, 6.0, 0.45, d, 15, MUTED)
text(s, 0.7, 6.15, 12, 0.6, "cd api && ./gradlew bootRun   →   http://localhost:8080 já com dados de exemplo", 16, INK, True)

# 11. Negócio
s = new_slide("Modelo de negócio e métricas (hipóteses)", "Negócio")
card(s, 0.7, 2.0, 5.8, 4.2, "Freemium",
     "Gratuito: lançamentos, resumo do mês, 1 meta e 20 leituras por IA/mês.\n\n"
     "Premium: leituras e metas ilimitadas, simulador de cortes e exportação.", PRIMARY, 16)
card(s, 6.8, 2.0, 5.8, 4.2, "Como medir sucesso",
     "≥ 10 lançamentos por usuário/semana\n≥ 50% vindos de foto ou voz\n≥ 80% das sugestões aceitas sem correção\n"
     "≥ 40% com meta ativa\n≥ 35% de retenção no 30º dia", GREEN, 16)

# 12. Roadmap
s = new_slide("Roadmap", "Próximos passos")
for i, (v, t, b, c) in enumerate([("v1", "Agora", "Backend com dados mockados, regras de negócio e 44 testes.", GREEN),
                                  ("v2", "Próxima", "Login JWT, PostgreSQL, IA real para recibos, voz e lista de compras.", PRIMARY),
                                  ("v3", "Depois", "App Android publicado, notificações de metas, simulador e Open Finance.", SECONDARY)]):
    x = 0.7 + i * 4.05
    box(s, x, 2.0, 3.8, 3.6, WHITE, "E2E8F0")
    box(s, x + 0.3, 2.3, 1.0, 0.6, c)
    text(s, x + 0.3, 2.37, 1.0, 0.5, v, 18, WHITE, True, PP_ALIGN.CENTER)
    text(s, x + 0.3, 3.1, 3.2, 0.5, t, 20, INK, True)
    text(s, x + 0.3, 3.65, 3.2, 1.8, b, 15, MUTED)

# 13. Encerramento
s = prs.slides.add_slide(BLANK)
s.background.fill.solid()
s.background.fill.fore_color.rgb = rgb(PRIMARY)
text(s, 0.9, 2.5, 11.5, 1.0, "Obrigado!", 54, WHITE, True)
text(s, 0.9, 3.6, 11.5, 1.2, ["Código: github.com/StefanyMikaelle/app-financas-ai-first",
                              "Telas: Figma — Fina · Telas da jornada (Android)"], 20, "E0E7FF")

out = HERE / "Fina-apresentacao.pptx"
prs.save(out)
print(out)
