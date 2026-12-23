package com.musicflow.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Paleta tomada del logo de Music Flow.
val FlowViolet = Color(0xFF8B3DFF)
val FlowBlue = Color(0xFF3D6BFF)
val FlowCyan = Color(0xFF00D8FF)
val FlowPink = Color(0xFFFF4FD8)
val FlowNavy = Color(0xFF0D0920)

val FlowBrush = Brush.linearGradient(listOf(FlowViolet, FlowBlue, FlowCyan))
val FlowBrushWarm = Brush.linearGradient(listOf(FlowViolet, FlowPink))

/** Mosaicos de color de Inicio. */
val TileBrushes = listOf(
    Brush.linearGradient(listOf(FlowPink, FlowViolet)),
    Brush.linearGradient(listOf(FlowViolet, FlowBlue)),
    Brush.linearGradient(listOf(FlowBlue, FlowCyan)),
    Brush.linearGradient(listOf(Color(0xFF00BFA5), FlowCyan)),
    Brush.linearGradient(listOf(Color(0xFFFF6D00), FlowPink)),
    Brush.linearGradient(listOf(Color(0xFF5E35B1), FlowPink)),
)

class Accent(val primary: Color, val secondary: Color)

val Accents = listOf(
    Accent(Color(0xFF7B5CFF), Color(0xFF00D4FF)), // Flow (logo)
    Accent(Color(0xFFFF4FD8), Color(0xFF8B3DFF)), // Neón
    Accent(Color(0xFF1AA7FF), Color(0xFF3D6BFF)), // Océano
    Accent(Color(0xFF1DE9B6), Color(0xFF1AA7FF)), // Menta
    Accent(Color(0xFFFFB300), Color(0xFFFF6D00)), // Ámbar
    Accent(Color(0xFFFF4D5E), Color(0xFFFF4FD8)), // Rubí
)

fun accentBrush(a: Accent) = Brush.linearGradient(listOf(a.primary, a.secondary))

@Composable
fun MusicFlowTheme(themeMode: Int, accentIndex: Int, content: @Composable () -> Unit) {
    val dark = when (themeMode) {
        1 -> false
        2, 3 -> true
        else -> isSystemInDarkTheme()
    }
    val amoled = themeMode == 3
    val accent = Accents[accentIndex.coerceIn(0, Accents.lastIndex)]
    MaterialTheme(colorScheme = scheme(dark, amoled, accent), content = content)
}

private fun scheme(dark: Boolean, amoled: Boolean, a: Accent): ColorScheme =
    if (dark) {
        val bg = if (amoled) Color.Black else FlowNavy
        val surface = if (amoled) Color(0xFF0B0B0F) else Color(0xFF171230)
        darkColorScheme(
            primary = a.primary,
            onPrimary = Color.White,
            primaryContainer = a.primary.copy(alpha = 0.22f).compositeOver(bg),
            onPrimaryContainer = Color.White,
            secondary = a.secondary,
            onSecondary = Color.Black,
            tertiary = FlowPink,
            background = bg,
            onBackground = Color(0xFFF1EEFF),
            surface = surface,
            onSurface = Color(0xFFF1EEFF),
            surfaceVariant = if (amoled) Color(0xFF16161C) else Color(0xFF241D45),
            onSurfaceVariant = Color(0xFFB9B2DA),
            outline = Color(0xFF4A4272),
            secondaryContainer = a.primary.copy(alpha = 0.28f).compositeOver(bg),
            onSecondaryContainer = Color.White,
            surfaceContainerLowest = bg,
            surfaceContainerLow = surface,
            surfaceContainer = surface,
            surfaceContainerHigh = if (amoled) Color(0xFF16161C) else Color(0xFF241D45),
            surfaceContainerHighest = if (amoled) Color(0xFF1E1E26) else Color(0xFF2C2454),
        )
    } else {
        val bg = Color(0xFFF8F6FF)
        lightColorScheme(
            primary = a.primary,
            onPrimary = Color.White,
            primaryContainer = a.primary.copy(alpha = 0.16f).compositeOver(bg),
            onPrimaryContainer = Color(0xFF150B2E),
            secondary = a.secondary,
            onSecondary = Color.Black,
            tertiary = FlowPink,
            background = bg,
            onBackground = Color(0xFF150B2E),
            surface = Color.White,
            onSurface = Color(0xFF150B2E),
            surfaceVariant = Color(0xFFEDE8FF),
            onSurfaceVariant = Color(0xFF5B5380),
            outline = Color(0xFFC9C1EE),
            secondaryContainer = a.primary.copy(alpha = 0.18f).compositeOver(bg),
            onSecondaryContainer = Color(0xFF150B2E),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color.White,
            surfaceContainer = Color.White,
            surfaceContainerHigh = Color(0xFFF1EDFF),
            surfaceContainerHighest = Color(0xFFEDE8FF),
        )
    }

private fun Color.compositeOver(bg: Color): Color {
    val a = alpha
    return Color(red * a + bg.red * (1 - a), green * a + bg.green * (1 - a), blue * a + bg.blue * (1 - a), 1f)
}
