# language: pt
Funcionalidade: Resumo do mês por categoria
  Como pessoa que quer gastar melhor
  Quero ver quanto entrou, quanto saiu e em quais categorias
  Para decidir onde cortar

  Cenário: Saldo e categoria com maior gasto
    Dado que não há lançamentos registrados
    E que recebi "5.000,00" de "Salário" neste mês
    E que gastei "1.200,00" com "Aluguel" neste mês
    E que gastei "300,00" com "Supermercado" neste mês
    Quando eu consulto o resumo do mês
    Então o saldo do mês é "3.500,00"
    E a categoria com maior gasto é "Moradia" com 80% das saídas
