package com.example.oursour.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Colores citricos de Our Sour
val VerdeLima = Color(0xFF5B8C2A)
val VerdeOscuro = Color(0xFF3E6118)
val Amarillo = Color(0xFFFFE9A8)
val Ambar = Color(0xFF8A5A00)
val CremaOscuro = Color(0xFFF1EBDD)
val Crema = Color(0xFFFFFBF2)
val Rojo = Color(0xFFB3261E)

private val colores = lightColorScheme(
    primary = VerdeLima,
    onPrimary = Color.White,
    secondary = Ambar,
    onSecondary = Color.White,
    secondaryContainer = Amarillo,
    onSecondaryContainer = Color(0xFF3B2F00),
    surfaceVariant = CremaOscuro,
    surfaceContainerHighest = CremaOscuro,
    background = Crema,
    surface = Crema,
    error = Rojo
)

@Composable
fun OurSourTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = colores,
        content = content
    )
}
