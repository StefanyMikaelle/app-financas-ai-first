package com.fina.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Income = Color(0xFF16A34A)
val Expense = Color(0xFFDC2626)
val Warning = Color(0xFFB45309)

@Composable
fun FinaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Color(0xFF4F46E5),
            secondary = Color(0xFF0EA5E9),
            background = Color(0xFFF8FAFC),
            surface = Color.White,
        ),
        content = content,
    )
}
