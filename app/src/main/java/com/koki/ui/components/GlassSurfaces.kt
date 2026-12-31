package com.koki.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.dp
import com.koki.ui.theme.Koki
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

val LocalHapticEnabled = staticCompositionLocalOf { true }

/** Animated ambient background: deep ink with slow aurora light. */
@Composable
fun KokiBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val p = Koki.palette
    val transition = rememberInfiniteTransition(label = "aurora")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(26_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )
    Box(modifier.fillMaxSize()) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(p.background, p.backgroundAlt, p.background),
                    start = Offset(0f, 0f),
                    end = Offset(w, h)
                )
            )
            val angle = phase * 2f * PI.toFloat()
            fun glow(cx: Float, cy: Float, radius: Float, color: Color, alpha: Float) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            color.copy(alpha = alpha),
                            color.copy(alpha = alpha * 0.35f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = radius
                    ),
                    radius = radius,
                    center = Offset(cx, cy)
                )
            }
            val baseAlpha = if (p.isDark) 0.30f else 0.52f
            glow(
                w * 0.16f + sin(angle) * w * 0.04f,
                h * 0.10f + cos(angle) * h * 0.03f,
                w * 0.72f, p.blobA, baseAlpha
            )
            glow(
                w * 0.88f + cos(angle + 1.6f) * w * 0.05f,
                h * 0.24f + sin(angle + 0.8f) * h * 0.05f,
                w * 0.66f, p.blobB, baseAlpha * 0.9f
            )
            glow(
                w * 0.55f + sin(angle + 3.1f) * w * 0.06f,
                h * 0.92f + cos(angle + 2.2f) * h * 0.03f,
                w * 0.70f, p.blobC, baseAlpha * 0.55f
            )
        }
        content()
    }
}

/**
 * Layered glass surface. Translucent gradient, bright top edge, dark bottom
 * edge, soft depth shadow and a specular sheen. The aurora behind it remains
 * visible, which gives the material its depth without blurring content.
 */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    tint: Color = Color.Transparent,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = Koki.palette
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.985f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
        label = "glassPress"
    )
    val surface = Modifier
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .shadow(
            elevation = if (p.isDark) 20.dp else 14.dp,
            shape = shape,
            ambientColor = p.glassShadow,
            spotColor = p.glassShadow
        )
        .clip(shape)
        .background(Brush.verticalGradient(listOf(p.glassTop, p.glassBottom)))
        .then(
            if (tint != Color.Transparent) {
                Modifier.background(
                    Brush.linearGradient(
                        colors = listOf(tint.copy(alpha = 0.20f), Color.Transparent, tint.copy(alpha = 0.05f)),
                        start = Offset.Zero,
                        end = Offset.Infinite
                    )
                )
            } else Modifier
        )
        .border(
            BorderStroke(
                1.dp,
                Brush.linearGradient(
                    colors = listOf(p.glassBorderTop, p.glassBorderBottom, p.glassBorderTop.copy(alpha = 0.45f))
                )
            ),
            shape
        )
    val clickable = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interaction,
            indication = null,
            onClickLabel = onClickLabel,
            onClick = onClick
        )
    } else Modifier

    Box(modifier.then(surface).then(clickable)) {
        Box(
            Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0f to p.sheen,
                        0.28f to Color.Transparent,
                        1f to Color.Transparent
                    )
                )
        )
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
        color = p.fieldBorder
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
            .background(color.copy(alpha = if (p.isDark) 0.16f else 0.12f))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(50))
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = color)
    }
}
