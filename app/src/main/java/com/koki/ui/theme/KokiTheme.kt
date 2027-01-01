package com.koki.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

/**
 * Koki visual system.
 *
 * Design direction adapted from the current iOS 27 / Liquid Glass language and
 * translated to native Android:
 *  - content gets calm, opaque standard materials with clear hierarchy;
 *  - controls, navigation and the floating dock use one translucent glass
 *    layer above the content (never glass on top of glass in content);
 *  - typography uses the platform font with strong weight contrast, tight
 *    display tracking and generous body line height, and never thin weights;
 *  - depth comes from concentric radii, hairline borders, soft shadows and a
 *    single accent color (Koki lime) instead of generic rainbow gradients;
 *  - motion is purposeful and disabled or reduced when the system animation
 *    scale is zero;
 *  - every interactive control keeps at least a 48 dp touch target.
 */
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
    val blobC: Color,
    // Opaque content surfaces (standard materials).
    val surface: Color,
    val surfaceRaised: Color,
    val surfaceSunken: Color,
    val separator: Color,
    val panelSurface: Color,
    val panelBorder: Color,
    val accentSoft: Color
)

val DarkKokiPalette = KokiPalette(
    isDark = true,
    background = Color(0xFF090B0A),
    backgroundAlt = Color(0xFF111513),
    ink = Color(0xFFF3F6F1),
    inkMuted = Color(0xFFA2ADA4),
    inkFaint = Color(0xFF6D7971),
    accent = Color(0xFFB9F26B),
    accentBright = Color(0xFFD8FF9B),
    accentSecondary = Color(0xFF5FE3C8),
    accentWarm = Color(0xFFFFB27A),
    danger = Color(0xFFFF7E76),
    warning = Color(0xFFFFC46B),
    onAccent = Color(0xFF081207),
    glassTop = Color(0x2EFFFFFF),
    glassBottom = Color(0x0DFFFFFF),
    glassBorderTop = Color(0x66FFFFFF),
    glassBorderBottom = Color(0x14FFFFFF),
    sheen = Color(0x1FFFFFFF),
    glassShadow = Color(0x99000000),
    fieldFill = Color(0xFF181E1B),
    fieldBorder = Color(0x1FFFFFFF),
    blobA = Color(0xFF39C9A0),
    blobB = Color(0xFF7FDC68),
    blobC = Color(0xFF2A5A48),
    surface = Color(0xFF121714),
    surfaceRaised = Color(0xFF1A211D),
    surfaceSunken = Color(0xFF0D110F),
    separator = Color(0x16FFFFFF),
    panelSurface = Color(0xFF121714),
    panelBorder = Color(0x24FFFFFF),
    accentSoft = Color(0x24B9F26B)
)

val LightKokiPalette = KokiPalette(
    isDark = false,
    background = Color(0xFFF1F0EA),
    backgroundAlt = Color(0xFFFBFAF6),
    ink = Color(0xFF101612),
    inkMuted = Color(0xFF5C675F),
    inkFaint = Color(0xFF8B958E),
    accent = Color(0xFF2F8B55),
    accentBright = Color(0xFF4EAA6E),
    accentSecondary = Color(0xFF0E9189),
    accentWarm = Color(0xFFD8733F),
    danger = Color(0xFFC43E38),
    warning = Color(0xFF9C6411),
    onAccent = Color(0xFFFFFFFF),
    glassTop = Color(0xC2FFFFFF),
    glassBottom = Color(0x8CFFFFFF),
    glassBorderTop = Color(0xFFFFFFFF),
    glassBorderBottom = Color(0x80FFFFFF),
    sheen = Color(0x80FFFFFF),
    glassShadow = Color(0x33404A42),
    fieldFill = Color(0xFFFFFFFF),
    fieldBorder = Color(0x1F101612),
    blobA = Color(0xFFA9DFC6),
    blobB = Color(0xFFD7EBB8),
    blobC = Color(0xFFE9E3D2),
    surface = Color(0xFFFFFFFF),
    surfaceRaised = Color(0xFFFFFFFF),
    surfaceSunken = Color(0xFFE8E7E0),
    separator = Color(0x14101612),
    panelSurface = Color(0xFFFBFAF6),
    panelBorder = Color(0x1F101612),
    accentSoft = Color(0x1F2F8B55)
)

val LocalKokiPalette = staticCompositionLocalOf { DarkKokiPalette }

object Koki {
    val palette: KokiPalette
        @Composable get() = LocalKokiPalette.current
}

/** Spacing scale (4 pt grid, larger steps for sections). */
object KokiSpacing {
    val xxs: Dp = 2.dp
    val xs: Dp = 4.dp
    val sm: Dp = 8.dp
    val md: Dp = 12.dp
    val lg: Dp = 16.dp
    val xl: Dp = 20.dp
    val xxl: Dp = 24.dp
    val hero: Dp = 32.dp
}

/** Concentric corner radii: inner elements always sit a step below their container. */
object KokiShapes {
    val chip: Dp = 999.dp
    val button: Dp = 999.dp
    val field: Dp = 16.dp
    val row: Dp = 18.dp
    val card: Dp = 24.dp
    val panel: Dp = 28.dp
    val sheet: Dp = 32.dp
}

/** Motion tokens; call sites honour [reducedMotion]. */
object KokiMotion {
    const val SCREEN_FADE_MS = 220
    const val SCREEN_SLIDE_MS = 280
    const val QUICK_MS = 160
    const val PRESS_SCALE = 0.975f

    @Composable
    fun reducedMotion(): Boolean {
        val context = LocalContext.current
        return remember(context) {
            try {
                Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
            } catch (_: Exception) {
                false
            }
        }
    }
}

private val KokiFont = FontFamily.SansSerif

val KokiTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = KokiFont, fontWeight = FontWeight.Bold, fontSize = 40.sp,
        lineHeight = 44.sp, letterSpacing = (-1.4).sp
    ),
    displayMedium = TextStyle(
        fontFamily = KokiFont, fontWeight = FontWeight.Bold, fontSize = 34.sp,
        lineHeight = 39.sp, letterSpacing = (-1.0).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = KokiFont, fontWeight = FontWeight.Bold, fontSize = 29.sp,
        lineHeight = 34.sp, letterSpacing = (-0.6).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = KokiFont, fontWeight = FontWeight.Bold, fontSize = 25.sp,
        lineHeight = 30.sp, letterSpacing = (-0.4).sp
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
        lineHeight = 19.sp, letterSpacing = 0.05.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = KokiFont, fontWeight = FontWeight.Normal, fontSize = 16.sp,
        lineHeight = 23.sp, letterSpacing = 0.05.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = KokiFont, fontWeight = FontWeight.Normal, fontSize = 14.sp,
        lineHeight = 20.sp, letterSpacing = 0.1.sp
    ),
    bodySmall = TextStyle(
        fontFamily = KokiFont, fontWeight = FontWeight.Normal, fontSize = 12.5.sp,
        lineHeight = 17.sp, letterSpacing = 0.15.sp
    ),
    labelLarge = TextStyle(
        fontFamily = KokiFont, fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
        lineHeight = 17.sp, letterSpacing = 0.2.sp
    ),
    labelMedium = TextStyle(
        fontFamily = KokiFont, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp,
        lineHeight = 15.sp, letterSpacing = 0.6.sp
    ),
    labelSmall = TextStyle(
        fontFamily = KokiFont, fontWeight = FontWeight.Medium, fontSize = 10.5.sp,
        lineHeight = 14.sp, letterSpacing = 0.7.sp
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
            primaryContainer = Color(0xFF23351F),
            onPrimaryContainer = palette.ink,
            secondary = palette.accentSecondary,
            onSecondary = palette.onAccent,
            tertiary = palette.accentWarm,
            background = palette.background,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
            surfaceVariant = palette.surfaceRaised,
            onSurfaceVariant = palette.inkMuted,
            outline = palette.fieldBorder,
            outlineVariant = palette.separator,
            error = palette.danger,
            onError = Color(0xFF2A0505),
            surfaceContainerLowest = palette.surfaceSunken,
            surfaceContainerLow = palette.surface,
            surfaceContainer = palette.surface,
            surfaceContainerHigh = palette.surfaceRaised,
            surfaceContainerHighest = Color(0xFF202823),
            inverseSurface = palette.ink,
            inverseOnSurface = palette.background
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            primaryContainer = Color(0xFFD7F2E0),
            onPrimaryContainer = palette.ink,
            secondary = palette.accentSecondary,
            onSecondary = Color.White,
            tertiary = palette.accentWarm,
            background = palette.background,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
            surfaceVariant = palette.surfaceSunken,
            onSurfaceVariant = palette.inkMuted,
            outline = palette.fieldBorder,
            outlineVariant = palette.separator,
            error = palette.danger,
            onError = Color.White,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFFCFCF9),
            surfaceContainer = Color(0xFFF7F6F1),
            surfaceContainerHigh = Color(0xFFF1F0EA),
            surfaceContainerHighest = Color(0xFFE7E5DD),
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
