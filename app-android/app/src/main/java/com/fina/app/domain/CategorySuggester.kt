package com.fina.app.domain

/** Sugere a categoria pela descrição. Única responsabilidade: texto -> categoria. */
class CategorySuggester {
    fun suggest(description: String, type: TransactionType): Category {
        val text = description.normalized()
        return Category.entries.firstOrNull { it.type == type && it.matches(text) } ?: Category.fallback(type)
    }
}
