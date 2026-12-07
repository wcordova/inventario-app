package com.desarrollocreativo.vendedoras.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.desarrollocreativo.vendedoras.R

/**
 * Rosewood for actions and prices, sky blue for people and chips, sand for the page.
 * Blue sits cool against the warm sand, so those blocks read apart from the rose.
 */
private val Rosewood = Color(0xFF9B4A5C)
private val RosewoodDeep = Color(0xFF6F3342)
private val Blush = Color(0xFFF5E4E9)
private val Ink = Color(0xFF2C261F)
private val InkMuted = Color(0xFF6F675F)
private val Sand = Color(0xFFF3EBDF)
private val Panel = Color(0xFFFFFFFF)
private val Line = Color(0xFFD9D0C3)
private val SandMist = Color(0xFFE7DFD2)
private val Danger = Color(0xFFC23B4B)
private val Sky = Color(0xFF1F6396)
private val SkySoft = Color(0xFFD0E8FA)
private val SkyDeep = Color(0xFF163E5C)

private val colors = lightColorScheme(
    primary = Rosewood,
    onPrimary = Color.White,
    primaryContainer = Blush,
    onPrimaryContainer = RosewoodDeep,
    secondary = Ink,
    onSecondary = Color.White,
    secondaryContainer = SandMist,
    onSecondaryContainer = Ink,
    tertiary = Sky,
    onTertiary = Color.White,
    tertiaryContainer = SkySoft,
    onTertiaryContainer = SkyDeep,
    background = Sand,
    onBackground = Ink,
    surface = Panel,
    onSurface = Ink,
    surfaceVariant = SandMist,
    onSurfaceVariant = InkMuted,
    outline = Line,
    outlineVariant = Color(0xFFE4DCCF),
    error = Danger,
    onError = Color.White,
    errorContainer = Color(0xFFF9E0E3),
    onErrorContainer = Color(0xFF7A1F2B),
)

private val Display = FontFamily(
    Font(R.font.fraunces_semibold, FontWeight.SemiBold),
    Font(R.font.fraunces_semibold, FontWeight.Bold),
)

private val type = Typography(
    displaySmall = TextStyle(
        fontFamily = Display,
        fontSize = 42.sp,
        lineHeight = 48.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = Display,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        fontWeight = FontWeight.Bold,
    ),
    headlineSmall = TextStyle(
        fontFamily = Display,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    titleLarge = TextStyle(
        fontFamily = Display,
        fontSize = 22.sp,
        lineHeight = 28.sp,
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
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

object Space {
    val screen = 20.dp
    val tight = 8.dp
    val mid = 12.dp
    val section = 24.dp
}

object AppColors {
    val success = Sky
    /** Warm stand-in when a product has no photo. */
    val blush = Blush
    /** Soft fill for chips, people and empty states. */
    val accentSoft = SkySoft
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
