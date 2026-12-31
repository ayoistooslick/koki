package com.koki.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

@Immutable
data class KokiPalette(
    val isDark: Boolean,
    val background: Color,
    val backgroundAlt: Color,
    val ink: Color,
    val inkMuted: Color,
    val inkFaint: Color,
    val accent: Color,
    val accentBright: Color,
    val accentSecondary: Color,
    val accentWarm: Color,
    val danger: Color,
    val warning: Color,
    val onAccent: Color,
    val glassTop: Color,
    val glassBottom: Color,
    val glassBorderTop: Color,
    val glassBorderBottom: Color,
    val sheen: Color,
    val glassShadow: Color,
    val fieldFill: Color,
    val fieldBorder: Color,
    val blobA: Color,
    val blobB: Color,
    val blobC: Color
)

val DarkKokiPalette = KokiPalette(
    isDark = true,
    background = Color(0xFF05070F),
    backgroundAlt = Color(0xFF0B1120),
    ink = Color(0xFFF2F6FF),
    inkMuted = Color(0xFF9BA8C8),
    inkFaint = Color(0xFF6A7796),
    accent = Color(0xFFB8F36B),
    accentBright = Color(0xFFD6FF93),
    accentSecondary = Color(0xFF5EEAD4),
    accentWarm = Color(0xFFFFB27A),
    danger = Color(0xFFFF7E7E),
    warning = Color(0xFFFFC46B),
    onAccent = Color(0xFF07120D),
    glassTop = Color(0x26FFFFFF),
    glassBottom = Color(0x0AFFFFFF),
    glassBorderTop = Color(0x5CFFFFFF),
    glassBorderBottom = Color(0x12FFFFFF),
    sheen = Color(0x1AFFFFFF),
    glassShadow = Color(0x99000000),
    fieldFill = Color(0x14FFFFFF),
    fieldBorder = Color(0x2BFFFFFF),
    blobA = Color(0xFF2DD4BF),
    blobB = Color(0xFF6366F1),
    blobC = Color(0xFFA3E635)
)

val LightKokiPalette = KokiPalette(
    isDark = false,
    background = Color(0xFFEDF2FB),
    backgroundAlt = Color(0xFFF7FAFF),
    ink = Color(0xFF0B1222),
    inkMuted = Color(0xFF5B6785),
    inkFaint = Color(0xFF909BB5),
    accent = Color(0xFF2E9F6C),
    accentBright = Color(0xFF8FE06A),
    accentSecondary = Color(0xFF0E9F98),
    accentWarm = Color(0xFFE07A4A),
    danger = Color(0xFFD14343),
    warning = Color(0xFFB7791F),
    onAccent = Color(0xFF06140E),
    glassTop = Color(0xB8FFFFFF),
    glassBottom = Color(0x66FFFFFF),
    glassBorderTop = Color(0xF2FFFFFF),
    glassBorderBottom = Color(0x66FFFFFF),
    sheen = Color(0x73FFFFFF),
    glassShadow = Color(0x664A5A80),
    fieldFill = Color(0x8CFFFFFF),
    fieldBorder = Color(0x1F0F172A),
    blobA = Color(0xFF7DD3FC),
    blobB = Color(0xFFA5B4FC),
    blobC = Color(0xFFBBF7D0)
)

val LocalKokiPalette = staticCompositionLocalOf { DarkKokiPalette }

object Koki {
    val palette: KokiPalette
        @Composable get() = LocalKokiPalette.current
}

private val KokiFont = FontFamily.SansSerif

val KokiTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = KokiFont, fontWeight = FontWeight.Bold, fontSize = 38.sp,
        lineHeight = 42.sp, letterSpacing = (-1.0).sp
    ),
    displayMedium = TextStyle(
        fontFamily = KokiFont, fontWeight = FontWeight.Bold, fontSize = 32.sp,
        lineHeight = 36.sp, letterSpacing = (-0.8).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = KokiFont, fontWeight = FontWeight.Bold, fontSize = 28.sp,
        lineHeight = 33.sp, letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = KokiFont, fontWeight = FontWeight.Bold, fontSize = 24.sp,
        lineHeight = 29.sp, letterSpacing = (-0.3).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = KokiFont, fontWeight = FontWeight.SemiBold, fontSize = 21.sp,
        lineHeight = 26.sp, letterSpacing = (-0.2).sp
    ),
    titleLarge = TextStyle(
        fontFamily = KokiFont, fontWeight = FontWeight.SemiBold, fontSize = 19.sp,
        lineHeight = 24.sp, letterSpacing = (-0.1).sp
    ),
    titleMedium = TextStyle(
        fontFamily = KokiFont, fontWeight = FontWeight.SemiBold, fontSize = 16.sp,
        lineHeight = 21.sp, letterSpacing = 0.sp
    ),
    titleSmall = TextStyle(
        fontFamily = KokiFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
        lineHeight = 19.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = KokiFont, fontWeight = FontWeight.Normal, fontSize = 15.sp,
        lineHeight = 22.sp, letterSpacing = 0.1.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = KokiFont, fontWeight = FontWeight.Normal, fontSize = 14.sp,
        lineHeight = 20.sp, letterSpacing = 0.1.sp
    ),
    bodySmall = TextStyle(
        fontFamily = KokiFont, fontWeight = FontWeight.Normal, fontSize = 12.sp,
        lineHeight = 17.sp, letterSpacing = 0.15.sp
    ),
    labelLarge = TextStyle(
        fontFamily = KokiFont, fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
        lineHeight = 17.sp, letterSpacing = 0.5.sp
    ),
    labelMedium = TextStyle(
        fontFamily = KokiFont, fontWeight = FontWeight.Medium, fontSize = 11.sp,
        lineHeight = 15.sp, letterSpacing = 0.8.sp
    ),
    labelSmall = TextStyle(
        fontFamily = KokiFont, fontWeight = FontWeight.Medium, fontSize = 10.sp,
        lineHeight = 14.sp, letterSpacing = 0.9.sp
    )
)

private fun Context.findActivity(): Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

@Composable
fun KokiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkKokiPalette else LightKokiPalette
    val colors = if (darkTheme) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            primaryContainer = Color(0xFF22331C),
            onPrimaryContainer = palette.ink,
            secondary = palette.accentSecondary,
            onSecondary = palette.onAccent,
            tertiary = palette.accentWarm,
            background = palette.background,
            onBackground = palette.ink,
            surface = palette.backgroundAlt,
            onSurface = palette.ink,
            surfaceVariant = Color(0xFF1A2236),
            onSurfaceVariant = palette.inkMuted,
            outline = palette.fieldBorder,
            outlineVariant = palette.fieldBorder,
            error = palette.danger,
            onError = Color(0xFF2A0505),
            surfaceContainerLowest = Color(0xFF080C16),
            surfaceContainerLow = Color(0xFF0D1424),
            surfaceContainer = Color(0xFF101828),
            surfaceContainerHigh = Color(0xFF141D30),
            surfaceContainerHighest = Color(0xFF182238),
            inverseSurface = palette.ink,
            inverseOnSurface = palette.background
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            primaryContainer = Color(0xFFD8F5E4),
            onPrimaryContainer = palette.ink,
            secondary = palette.accentSecondary,
            onSecondary = palette.onAccent,
            tertiary = palette.accentWarm,
            background = palette.background,
            onBackground = palette.ink,
            surface = palette.backgroundAlt,
            onSurface = palette.ink,
            surfaceVariant = Color(0xFFE7EEF9),
            onSurfaceVariant = palette.inkMuted,
            outline = palette.fieldBorder,
            outlineVariant = palette.fieldBorder,
            error = palette.danger,
            onError = Color.White,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFF9FBFF),
            surfaceContainer = Color(0xFFF1F5FC),
            surfaceContainerHigh = Color(0xFFEBF1FA),
            surfaceContainerHighest = Color(0xFFE4ECF7),
            inverseSurface = palette.ink,
            inverseOnSurface = palette.backgroundAlt
        )
    }

    val view = LocalView.current
    val inPreview = LocalInspectionMode.current
    if (!inPreview) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalKokiPalette provides palette) {
        MaterialTheme(
            colorScheme = colors,
            typography = KokiTypography,
            content = content
        )
    }
}
