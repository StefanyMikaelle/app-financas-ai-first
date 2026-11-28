# language: pt
Funcionalidade: Leitura de recibo pela IA (mockada)
  Como pessoa sem tempo para digitar
  Quero fotografar o recibo e receber os dados preenchidos
  Para só conferir e salvar

  Cenário: A leitura sugere os dados, mas nada é salvo sem confirmação
    Dado que não há lançamentos registrados
    Quando eu envio a foto de um recibo
    Então recebo o estabelecimento, o total, os itens e uma categoria sugerida
    E existe 0 lançamento salvo
