package com.koki.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.koki.ui.theme.Koki
import com.koki.ui.theme.KokiShapes

val LocalHapticEnabled = staticCompositionLocalOf { true }

/** A quiet, opaque canvas. No animated glow, blur or translucent layers. */
@Composable
fun KokiBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Koki.palette.background),
        content = content
    )
}

/** Standard content surface used across screens and task panels. */
@Composable
fun KokiPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(KokiShapes.card),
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
        targetValue = if (pressed && onClick != null) 0.985f else 1f,
        animationSpec = spring(
            dampingRatio = 0.82f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "panelPress"
    )
    val fill = if (tint == Color.Transparent) {
        p.surface
    } else {
        tint.copy(alpha = 0.065f).compositeOver(p.surface)
    }
    val surfaceModifier = Modifier
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .shadow(
            elevation = if (onClick != null && !pressed) 2.dp else 0.dp,
            shape = shape,
            ambientColor = p.ink.copy(alpha = 0.07f),
            spotColor = p.ink.copy(alpha = 0.07f)
        )
        .clip(shape)
        .background(fill)
        .border(BorderStroke(1.dp, p.panelBorder), shape)

    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interaction,
            indication = null,
            role = Role.Button,
            onClickLabel = onClickLabel,
            onClick = onClick
        )
    } else Modifier

    Box(modifier.then(surfaceModifier).then(clickModifier)) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

/**
 * Source-compatible wrapper for older screens. The old glass flag is ignored:
 * every panel now renders as the same opaque, accessible surface.
 */
@Suppress("DEPRECATION", "UNUSED_PARAMETER")
@Deprecated("Use KokiPanel. Panels are now always opaque.")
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
    KokiPanel(
        modifier = modifier,
        shape = shape,
        tint = tint,
        contentPadding = contentPadding,
        onClick = onClick,
        onClickLabel = onClickLabel,
        content = content
    )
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
            .clip(RoundedCornerShape(KokiShapes.chip))
            .background(color.copy(alpha = if (p.isDark) 0.20f else 0.13f))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelSmall,
            color = color
        )
    }
}
