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
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.koki.R
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

/**
 * Koki's visual language: warm paper, dark ink, forest green and quiet clay.
 *
 * Keep the palette semantic. Components should ask for a role (accent, danger,
 * surface, muted ink), not invent their own one-off colors.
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
    val fieldFill: Color,
    val fieldBorder: Color,
    val blobA: Color,
    val blobB: Color,
    val blobC: Color,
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
    background = Color(0xFF151B17),
    backgroundAlt = Color(0xFF1B241D),
    ink = Color(0xFFF2F0E7),
    inkMuted = Color(0xFFB3BAAF),
    inkFaint = Color(0xFF858E83),
    accent = Color(0xFFAFC39E),
    accentBright = Color(0xFFC5D5B2),
    accentSecondary = Color(0xFFD18A68),
    accentWarm = Color(0xFFE3B765),
    danger = Color(0xFFFF8D7B),
    warning = Color(0xFFE7BF6A),
    onAccent = Color(0xFF182018),
    fieldFill = Color(0xFF242D26),
    fieldBorder = Color(0x35F2F0E7),
    blobA = Color(0xFF35483A),
    blobB = Color(0xFF29392E),
    blobC = Color(0xFF222B24),
    surface = Color(0xFF202820),
    surfaceRaised = Color(0xFF29332B),
    surfaceSunken = Color(0xFF121712),
    separator = Color(0x26F2F0E7),
    panelSurface = Color(0xFF1E261F),
    panelBorder = Color(0x2DF2F0E7),
    accentSoft = Color(0x2AAFC39E)
)

val LightKokiPalette = KokiPalette(
    isDark = false,
    background = Color(0xFFF4F1E8),
    backgroundAlt = Color(0xFFECE8DE),
    ink = Color(0xFF202821),
    inkMuted = Color(0xFF626C63),
    inkFaint = Color(0xFF899289),
    accent = Color(0xFF456A4F),
    accentBright = Color(0xFF5B8060),
    accentSecondary = Color(0xFFB86B4D),
    accentWarm = Color(0xFFC18D3A),
    danger = Color(0xFFB44E43),
    warning = Color(0xFF8D641E),
    onAccent = Color(0xFFFFFFFF),
    fieldFill = Color(0xFFFFFDF8),
    fieldBorder = Color(0x24202821),
    blobA = Color(0xFFD8E0D0),
    blobB = Color(0xFFE8DFCA),
    blobC = Color(0xFFE8D9CD),
    surface = Color(0xFFFFFEFA),
    surfaceRaised = Color(0xFFFFFDF8),
    surfaceSunken = Color(0xFFEAE7DE),
    separator = Color(0x1F202821),
    panelSurface = Color(0xFFFEFCF6),
    panelBorder = Color(0x1F202821),
    accentSoft = Color(0x1F456A4F)
)

val LocalKokiPalette = staticCompositionLocalOf { DarkKokiPalette }

object Koki {
    val palette: KokiPalette
        @Composable get() = LocalKokiPalette.current
}

/** Four-point spacing rhythm, with larger steps reserved for sections. */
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

/** Functional controls are compact; larger containers get progressively softer corners. */
object KokiShapes {
    val chip: Dp = 12.dp
    val button: Dp = 14.dp
    val field: Dp = 14.dp
    val row: Dp = 16.dp
    val card: Dp = 20.dp
    val panel: Dp = 24.dp
    val sheet: Dp = 28.dp
}

/** Short, restrained transitions. Every call site can opt out for reduced motion. */
object KokiMotion {
    const val SCREEN_FADE_MS = 180
    const val SCREEN_SLIDE_MS = 220
    const val QUICK_MS = 140
    const val PRESS_SCALE = 0.985f

    @Composable
    fun reducedMotion(): Boolean {
        val context = LocalContext.current
        return remember(context) {
            try {
                Settings.Global.getFloat(
                    context.contentResolver,
                    Settings.Global.ANIMATOR_DURATION_SCALE,
                    1f
                ) == 0f
            } catch (_: Exception) {
                false
            }
        }
    }
}

/**
 * Manrope is bundled in res/font so every screen has the same typography
 * offline. A single variable font file supplies the full weight range.
 */
@OptIn(ExperimentalTextApi::class)
private val KokiFont = FontFamily(
    Font(R.font.manrope_variable, FontWeight.Light,
        variationSettings = FontVariation.Settings(FontVariation.weight(300))),
    Font(R.font.manrope_variable, FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(R.font.manrope_variable, FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500))),
    Font(R.font.manrope_variable, FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(R.font.manrope_variable, FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700))),
    Font(R.font.manrope_variable, FontWeight.ExtraBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(800)))
)

val KokiTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = KokiFont, fontWeight = FontWeight.ExtraBold, fontSize = 40.sp,
        lineHeight = 46.sp, letterSpacing = (-1.1).sp
    ),
    displayMedium = TextStyle(
        fontFamily = KokiFont, fontWeight = FontWeight.ExtraBold, fontSize = 33.sp,
        lineHeight = 39.sp, letterSpacing = (-0.8).sp
    ),
    displaySmall = TextStyle(
        fontFamily = KokiFont, fontWeight = FontWeight.Bold, fontSize = 29.sp,
        lineHeight = 35.sp, letterSpacing = (-0.6).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = KokiFont, fontWeight = FontWeight.Bold, fontSize = 27.sp,
        lineHeight = 33.sp, letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = KokiFont, fontWeight = FontWeight.Bold, fontSize = 23.sp,
        lineHeight = 29.sp, letterSpacing = (-0.35).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = KokiFont, fontWeight = FontWeight.SemiBold, fontSize = 20.sp,
        lineHeight = 26.sp, letterSpacing = (-0.2).sp
    ),
    titleLarge = TextStyle(
        fontFamily = KokiFont, fontWeight = FontWeight.SemiBold, fontSize = 18.sp,
        lineHeight = 24.sp, letterSpacing = (-0.1).sp
    ),
    titleMedium = TextStyle(
        fontFamily = KokiFont, fontWeight = FontWeight.SemiBold, fontSize = 16.sp,
        lineHeight = 22.sp, letterSpacing = 0.sp
    ),
    titleSmall = TextStyle(
        fontFamily = KokiFont, fontWeight = FontWeight.Medium, fontSize = 14.sp,
        lineHeight = 20.sp, letterSpacing = 0.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = KokiFont, fontWeight = FontWeight.Normal, fontSize = 16.sp,
        lineHeight = 24.sp, letterSpacing = 0.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = KokiFont, fontWeight = FontWeight.Normal, fontSize = 14.sp,
        lineHeight = 20.sp, letterSpacing = 0.02.sp
    ),
    bodySmall = TextStyle(
        fontFamily = KokiFont, fontWeight = FontWeight.Normal, fontSize = 13.sp,
        lineHeight = 18.sp, letterSpacing = 0.02.sp
    ),
    labelLarge = TextStyle(
        fontFamily = KokiFont, fontWeight = FontWeight.Bold, fontSize = 14.sp,
        lineHeight = 20.sp, letterSpacing = 0.sp
    ),
    labelMedium = TextStyle(
        fontFamily = KokiFont, fontWeight = FontWeight.SemiBold, fontSize = 12.sp,
        lineHeight = 16.sp, letterSpacing = 0.15.sp
    ),
    labelSmall = TextStyle(
        fontFamily = KokiFont, fontWeight = FontWeight.SemiBold, fontSize = 11.sp,
        lineHeight = 15.sp, letterSpacing = 0.2.sp
    )
)

private fun Context.findActivity(): Activity? {
    var context = this
    while (context is ContextWrapper) {
        if (context is Activity) return context
        context = context.baseContext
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
            primaryContainer = Color(0xFF344334),
            onPrimaryContainer = palette.ink,
            secondary = palette.accentSecondary,
            onSecondary = Color(0xFF24140E),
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
            onError = Color(0xFF2B0805),
            surfaceContainerLowest = palette.surfaceSunken,
            surfaceContainerLow = palette.surface,
            surfaceContainer = palette.surface,
            surfaceContainerHigh = palette.surfaceRaised,
            surfaceContainerHighest = Color(0xFF344036),
            inverseSurface = palette.ink,
            inverseOnSurface = palette.background
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            primaryContainer = Color(0xFFE1E9DE),
            onPrimaryContainer = Color(0xFF203323),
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
            surfaceContainerLow = palette.backgroundAlt,
            surfaceContainer = palette.surface,
            surfaceContainerHigh = Color(0xFFF0EDE4),
            surfaceContainerHighest = palette.surfaceSunken,
            inverseSurface = palette.ink,
            inverseOnSurface = palette.background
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
