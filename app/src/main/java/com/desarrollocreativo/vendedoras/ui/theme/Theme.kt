package com.desarrollocreativo.vendedoras.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF1C3D32)
private val InkSoft = Color(0xFF3E534A)
private val Paper = Color(0xFFF3F0E8)
private val Card = Color(0xFFFFFCF7)
private val Line = Color(0xFFD9D3C7)
private val Danger = Color(0xFF8E2F2F)

private val colors = lightColorScheme(
    primary = Ink,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE8E2),
    onPrimaryContainer = Ink,
    secondary = InkSoft,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE7E2D8),
    background = Paper,
    onBackground = Color(0xFF1C1B19),
    surface = Card,
    onSurface = Color(0xFF1C1B19),
    surfaceVariant = Color(0xFFECE7DE),
    onSurfaceVariant = Color(0xFF514C45),
    outline = Line,
    error = Danger,
    onError = Color.White,
    errorContainer = Color(0xFFF8E4E1),
    onErrorContainer = Color(0xFF5C1A1A),
)

private val type = Typography(
    headlineLarge = TextStyle(fontSize = 32.sp, lineHeight = 38.sp, fontWeight = FontWeight.SemiBold),
    headlineSmall = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium),
)

object Space {
    val screen = 16.dp
    val tight = 8.dp
    val section = 20.dp
}

@Composable
fun VendedorasTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, typography = type, content = content)
}

fun money(amount: Double?): String = "GTQ ${"%.2f".format(amount ?: 0.0)}"
