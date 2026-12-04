package com.fina.app.domain

import java.text.Normalizer

/** Minúsculas e sem acentos, para comparar textos digitados de formas diferentes. */
fun String.normalized(): String =
    Normalizer.normalize(lowercase().trim(), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").replace(Regex("\\s+"), " ")
