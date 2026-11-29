# language: pt
Funcionalidade: Registrar entradas e saídas
  Como pessoa que controla as próprias finanças
  Quero registrar gastos e entradas, inclusive parcelados
  Para saber exatamente para onde vai o meu dinheiro

  Contexto:
    Dado que não há lançamentos registrados

  Cenário: Compra parcelada vira parcelas mensais com centavos exatos
    Quando eu registro um gasto de "1.800,00" com a descrição "Tv 4k" em 10 parcelas
    Então são criadas 10 parcelas de "180,00"
    E a categoria sugerida é "Compras"

  Cenário: Lançamento repetido pede confirmação antes de salvar
    Dado que já registrei um gasto de "187,40" com a descrição "Supermercado Bom Preço"
    Quando eu registro um gasto de "187,40" com a descrição "Supermercado Bom Preço"
    Então o app avisa que o lançamento parece repetido
    E existe 1 lançamento salvo

  Cenário: Salvar mesmo assim depois do aviso de repetição
    Dado que já registrei um gasto de "187,40" com a descrição "Supermercado Bom Preço"
    Quando eu confirmo o gasto de "187,40" com a descrição "Supermercado Bom Preço" mesmo parecendo repetido
    Então existem 2 lançamentos salvos

  Esquema do Cenário: A categoria é sugerida pela descrição
    Quando eu registro um gasto de "50,00" com a descrição "<descrição>" em 1 parcelas
    Então a categoria sugerida é "<categoria>"

    Exemplos:
      | descrição            | categoria   |
      | Uber para o trabalho | Transporte  |
      | Farmácia Popular     | Saúde       |
      | Netflix              | Assinaturas |
      | Presente da Ana      | Outros      |
