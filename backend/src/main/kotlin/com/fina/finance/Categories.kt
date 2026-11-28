package com.fina.finance

import com.fina.common.normalizeText

enum class TransactionType { ENTRADA, SAIDA }

enum class TransactionSource { FOTO, IMAGEM, VOZ, TEXTO, MANUAL }

data class Category(val id: String, val label: String, val type: TransactionType, val keywords: List<String>)

object Categories {
    private val S = TransactionType.SAIDA
    private val E = TransactionType.ENTRADA

    val all = listOf(
        Category("mercado", "Mercado", S, listOf("mercado", "supermercado", "atacad", "carrefour", "assai", "extra", "pao de acucar", "hortifruti", "sacolao")),
        Category("alimentacao", "Alimentação", S, listOf("restaurante", "lanche", "ifood", "padaria", "pizza", "hamburguer", "burger", "cafe", "bar ", "almoco", "jantar", "mcdonald", "subway", "acai")),
        Category("transporte", "Transporte", S, listOf("uber", "99pop", "99 taxi", "taxi", "combustivel", "gasolina", "posto", "shell", "ipiranga", "estacionamento", "onibus", "metro", "pedagio")),
        Category("moradia", "Moradia", S, listOf("aluguel", "condominio", "luz", "energia", "enel", "cemig", "agua", "sabesp", "gas", "internet", "iptu")),
        Category("saude", "Saúde", S, listOf("farmacia", "drogaria", "droga", "medico", "consulta", "exame", "hospital", "dentista", "plano de saude", "academia")),
        Category("educacao", "Educação", S, listOf("escola", "faculdade", "curso", "livro", "livraria", "mensalidade", "udemy", "alura")),
        Category("lazer", "Lazer", S, listOf("cinema", "show", "ingresso", "viagem", "hotel", "parque", "teatro", "balada")),
        Category("assinaturas", "Assinaturas", S, listOf("netflix", "spotify", "disney", "prime", "hbo", "max", "youtube", "icloud", "google one", "assinatura", "globoplay")),
        Category("compras", "Compras", S, listOf("loja", "shopping", "amazon", "mercado livre", "shopee", "magalu", "renner", "roupa", "sapato", "tenis", "eletronico", "eletrodomestico", "tv", "televisao", "celular", "notebook", "geladeira", "fogao", "presente")),
        Category("outros", "Outros", S, emptyList()),
        Category("salario", "Salário", E, listOf("salario", "pagamento", "holerite", "pro labore", "pro-labore")),
        Category("outras_entradas", "Outras entradas", E, listOf("pix recebido", "recebi", "freela", "reembolso", "venda", "rendimento")),
    )

    private val byId = all.associateBy { it.id }

    fun isValid(id: String?) = id != null && id in byId

    fun label(id: String) = byId[id]?.label ?: id

    fun fallback(type: TransactionType) = if (type == TransactionType.ENTRADA) "outras_entradas" else "outros"

    fun sanitize(id: String?, type: TransactionType) = if (isValid(id)) id!! else fallback(type)

    /** Short keywords ("tv") must start a word so they don't match inside other words. */
    private fun matches(haystack: String, keyword: String) =
        if (keyword.length <= 3) Regex("\\b${Regex.escape(keyword)}\\b").containsMatchIn(haystack) else haystack.contains(keyword)

    fun suggest(text: String, type: TransactionType, rules: List<CategoryRule> = emptyList()): String {
        val haystack = " ${normalizeText(text)} "
        rules.firstOrNull { haystack.contains(normalizeText(it.pattern).trim()) }?.let { return it.categoryId }
        return all.firstOrNull { c -> c.type == type && c.keywords.any { matches(haystack, normalizeText(it)) } }?.id
            ?: fallback(type)
    }
}
