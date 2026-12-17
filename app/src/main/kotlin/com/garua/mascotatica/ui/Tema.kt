package com.garua.mascotatica.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

class ColoresSelva(
    val fondo: Color, val caja: Color, val acento: Color, val texto: Color,
    val hambre: Color, val felicidad: Color, val limpieza: Color, val rojo: Color,
)

val SelvaClara = ColoresSelva(
    fondo = Color(0xFFE4EFD9), caja = Color(0xFFC9DDB9), acento = Color(0xFF2F6B3A), texto = Color(0xFF1F3A22),
    hambre = Color(0xFF8A5A2B), felicidad = Color(0xFF2F7D3A), limpieza = Color(0xFF2C7487), rojo = Color(0xFFB3261E),
)
val SelvaNoche = ColoresSelva(
    fondo = Color(0xFF14261A), caja = Color(0xFF24402C), acento = Color(0xFF8FD18B), texto = Color(0xFFFFFFFF),
    hambre = Color(0xFF8A5A2B), felicidad = Color(0xFF2F7D3A), limpieza = Color(0xFF2C7487), rojo = Color(0xFFB3261E),
)

val LocalSelva = staticCompositionLocalOf { SelvaClara }

@Composable
fun TemaMascotica(content: @Composable () -> Unit) {
    val oscuro = isSystemInDarkTheme()
    val colores = if (oscuro) SelvaNoche else SelvaClara
    CompositionLocalProvider(LocalSelva provides colores) {
        MaterialTheme(
            colorScheme = if (oscuro) darkColorScheme() else lightColorScheme(),
            content = content,
        )
    }
}
