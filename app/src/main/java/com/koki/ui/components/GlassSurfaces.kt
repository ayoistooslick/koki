package com.koki.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.koki.ui.theme.Koki
import com.koki.ui.theme.KokiShapes

val LocalHapticEnabled = staticCompositionLocalOf { true }

/**
 * Calm ambient backdrop. A soft paper/ink gradient with two large, static
 * light pools. It paints once and does not animate, which keeps scrolling and
 * the character at full frame rate and saves battery.
 */
@Composable
fun KokiBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val p = Koki.palette
    Box(modifier.fillMaxSize()) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(p.backgroundAlt, p.background, p.backgroundAlt),
                    start = Offset(0f, 0f),
                    end = Offset(w, h)
                )
            )
            fun glow(cx: Float, cy: Float, radius: Float, color: Color, alpha: Float) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            color.copy(alpha = alpha),
                            color.copy(alpha = alpha * 0.32f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = radius
                    ),
                    radius = radius,
                    center = Offset(cx, cy)
                )
            }
            val baseAlpha = if (p.isDark) 0.20f else 0.42f
            glow(w * 0.12f, h * 0.06f, w * 0.85f, p.blobB, baseAlpha)
            glow(w * 0.95f, h * 0.30f, w * 0.75f, p.blobA, baseAlpha * 0.8f)
            glow(w * 0.45f, h * 1.0f, w * 0.9f, p.blobC, baseAlpha * 0.35f)
        }
        content()
    }
}

/**
 * Content surface. By default this is an opaque standard material: a calm
 * gradient from [KokiPalette.surfaceRaised] to [KokiPalette.surface], a
 * hairline border and a soft shadow. Content is never glass on glass.
 *
 * Set [glass] = true only for the control layer (navigation pills, floating
 * docks) that sits above content.
 */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(KokiShapes.card),
    tint: Color = Color.Transparent,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    glass: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = Koki.palette
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.985f else 1f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium),
        label = "surfacePress"
    )
    val fill = if (glass) {
        Brush.verticalGradient(listOf(p.glassTop, p.glassBottom))
    } else if (p.isDark) {
        Brush.verticalGradient(listOf(p.surfaceRaised, p.surface))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFFDFCF8)))
    }
    val stroke = if (glass) {
        Brush.linearGradient(listOf(p.glassBorderTop, p.glassBorderBottom, p.glassBorderTop.copy(alpha = 0.45f)))
    } else {
        Brush.linearGradient(listOf(p.panelBorder, p.panelBorder.copy(alpha = 0.55f)))
    }
    val surface = Modifier
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .shadow(
            elevation = if (glass) (if (p.isDark) 22.dp else 16.dp) else (if (p.isDark) 14.dp else 10.dp),
            shape = shape,
            ambientColor = p.glassShadow,
            spotColor = p.glassShadow
        )
        .clip(shape)
        .background(fill)
        .then(
            if (tint != Color.Transparent) {
                Modifier.background(
                    Brush.linearGradient(
                        colors = listOf(tint.copy(alpha = 0.16f), Color.Transparent, tint.copy(alpha = 0.04f)),
                        start = Offset.Zero,
                        end = Offset.Infinite
                    )
                )
            } else Modifier
        )
        .border(BorderStroke(1.dp, stroke), shape)
    val clickable = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interaction,
            indication = null,
            onClickLabel = onClickLabel,
            onClick = onClick
        )
    } else Modifier

    Box(modifier.then(surface).then(clickable)) {
        if (glass) {
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0f to p.sheen,
                            0.30f to Color.Transparent,
                            1f to Color.Transparent
                        )
                    )
            )
        }
        Column(Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun KokiSectionLabel(text: String, modifier: Modifier = Modifier) {
    val p = Koki.palette
    Text(
        text.uppercase(),
        modifier = modifier,
        style = MaterialTheme.typography.labelMedium,
        color = p.inkMuted
    )
}

@Composable
fun GlassDivider(modifier: Modifier = Modifier) {
    val p = Koki.palette
    HorizontalDivider(
        modifier = modifier.fillMaxWidth(),
        thickness = 1.dp,
        color = p.separator
    )
}

@Composable
fun StatusBadge(
    text: String,
    modifier: Modifier = Modifier,
    ok: Boolean = false,
    warn: Boolean = false,
    neutral: Boolean = false
) {
    val p = Koki.palette
    val color = when {
        neutral -> p.inkMuted
        ok -> p.accent
        warn -> p.warning
        else -> p.danger
    }
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = if (p.isDark) 0.18f else 0.12f))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = color)
    }
}
