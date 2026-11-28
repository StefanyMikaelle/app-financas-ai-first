# language: pt
Funcionalidade: Metas de compra
  Como pessoa que quer comprar algo
  Quero saber quanto guardar por mês, semana e dia
  Para chegar ao valor dentro do prazo

  Contexto:
    Dado que não há metas cadastradas

  Cenário: Plano de economia mensal arredondado para cima
    Quando eu crio a meta "Notebook" de "4.000,00" para daqui a 12 meses
    Então devo guardar "333,34" por mês

  Cenário: Depósito atualiza o progresso
    Dado que tenho a meta "Viagem" de "1.000,00" para daqui a 10 meses
    Quando eu deposito "250,00" na meta "Viagem"
    Então o progresso da meta é de 25%

  Cenário: Meta atingida fica concluída
    Dado que tenho a meta "Celular" de "1.000,00" para daqui a 5 meses
    Quando eu deposito "1.000,00" na meta "Celular"
    Então a meta está concluída e não pede mais economia
