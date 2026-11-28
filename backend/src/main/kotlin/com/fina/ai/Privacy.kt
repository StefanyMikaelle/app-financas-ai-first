package com.fina.ai

object Privacy {
    private val LONG_NUMBER = Regex("\\d(?:[\\s\\u00a0.\\-]?\\d){10,}")
    const val HIDDEN_NUMBER = "[número oculto]"

    /** Hides any run of 11+ digits (CPF, card, account) before text leaves the server. */
    fun mask(text: String) = LONG_NUMBER.replace(text, HIDDEN_NUMBER)
}
