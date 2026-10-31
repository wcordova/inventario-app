package com.desarrollocreativo.vendedoras.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Boutique moda femenina: rosewood profundo + blush suave + perla.
 * Elegante y vistosa, sin rosa chicle ni teal genérico de POS.
 */
private val Rosewood = Color(0xFF9B4A5C)
private val RosewoodDeep = Color(0xFF6F3342)
private val Blush = Color(0xFFF5E4E9)
private val Ink = Color(0xFF2A2226)
private val InkMuted = Color(0xFF7A6B70)
private val Pearl = Color(0xFFF8F3F5)
private val Panel = Color(0xFFFFFBFC)
private val Line = Color(0xFFE4D4DA)
private val PlumMist = Color(0xFFEFE4E8)
private val Danger = Color(0xFFC23B4B)
private val Sage = Color(0xFF5B7C6A)

private val colors = lightColorScheme(
    primary = Rosewood,
    onPrimary = Color.White,
    primaryContainer = Blush,
    onPrimaryContainer = RosewoodDeep,
    secondary = Ink,
    onSecondary = Color.White,
    secondaryContainer = PlumMist,
    onSecondaryContainer = Ink,
    tertiary = Sage,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDDE8E2),
    onTertiaryContainer = Color(0xFF2F453A),
    background = Pearl,
    onBackground = Ink,
    surface = Panel,
    onSurface = Ink,
    surfaceVariant = PlumMist,
    onSurfaceVariant = InkMuted,
    outline = Line,
    outlineVariant = Color(0xFFECDFE4),
    error = Danger,
    onError = Color.White,
    errorContainer = Color(0xFFF9E0E3),
    onErrorContainer = Color(0xFF7A1F2B),
)

private val type = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        fontWeight = FontWeight.Bold,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
    ),
)

private val shapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

object Space {
    val screen = 20.dp
    val tight = 8.dp
    val mid = 12.dp
    val section = 24.dp
}

object AppColors {
    val success = Sage
    /** Soft fill for chips, avatars, selection cards. */
    val accentSoft = Blush
}

@Composable
fun VendedorasTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = colors,
        typography = type,
        shapes = shapes,
        content = content,
    )
}

fun money(amount: Double?): String = "Q ${"%.2f".format(amount ?: 0.0)}"
