package com.fina.app.domain

enum class TransactionType { INCOME, EXPENSE }

enum class Category(val label: String, val type: TransactionType, private val keywords: List<String>) {
    MARKET("Mercado", TransactionType.EXPENSE, listOf("mercado", "supermercado*", "atacad*", "hortifruti", "padaria")),
    FOOD("Alimentação", TransactionType.EXPENSE, listOf("restaurante", "ifood", "lanche", "pizza", "cafe")),
    TRANSPORT("Transporte", TransactionType.EXPENSE, listOf("uber", "99", "combustivel", "gasolina", "onibus", "metro")),
    HOUSING("Moradia", TransactionType.EXPENSE, listOf("aluguel", "condominio", "luz", "agua", "internet")),
    HEALTH("Saúde", TransactionType.EXPENSE, listOf("farmacia", "drogaria", "consulta", "plano de saude")),
    EDUCATION("Educação", TransactionType.EXPENSE, listOf("curso", "faculdade", "livro", "escola")),
    LEISURE("Lazer", TransactionType.EXPENSE, listOf("cinema", "show", "viagem", "bar")),
    SUBSCRIPTIONS("Assinaturas", TransactionType.EXPENSE, listOf("netflix", "spotify", "assinatura*")),
    SHOPPING("Compras", TransactionType.EXPENSE, listOf("loja", "roupa*", "celular", "notebook", "tv", "eletro*")),
    OTHER_EXPENSE("Outros", TransactionType.EXPENSE, emptyList()),
    SALARY("Salário", TransactionType.INCOME, listOf("salario", "pagamento", "holerite")),
    OTHER_INCOME("Outras entradas", TransactionType.INCOME, listOf("pix recebido", "reembolso", "venda*"));

    /** Palavra inteira, aceitando plural; com `*` no fim, vale como prefixo ("atacad*" casa com "atacadao"). */
    fun matches(normalizedText: String) = keywords.any { keyword ->
        val prefix = keyword.endsWith("*")
        val word = Regex.escape(keyword.removeSuffix("*"))
        Regex(if (prefix) "(^|\\W)$word" else "(^|\\W)$word(s|es)?($|\\W)").containsMatchIn(normalizedText)
    }

    companion object {
        fun fallback(type: TransactionType) = if (type == TransactionType.INCOME) OTHER_INCOME else OTHER_EXPENSE
    }
}
