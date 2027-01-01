package com.koki.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.koki.ui.theme.Koki
import com.koki.ui.theme.KokiMotion

@Composable
private fun primaryGradient(): Brush {
    val p = Koki.palette
    return if (p.isDark) {
        Brush.horizontalGradient(listOf(p.accentBright, p.accent))
    } else {
        Brush.horizontalGradient(listOf(Color(0xFF2F8B55), Color(0xFF1F6B41)))
    }
}

/** Primary action. Solid accent pill with soft glow, bold label, 50 dp tall. */
@Composable
fun KokiPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    val p = Koki.palette
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed && enabled) KokiMotion.PRESS_SCALE else 1f,
        label = "primaryScale"
    )
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticEnabled.current
    val shape = RoundedCornerShape(50)
    Row(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .shadow(
                elevation = if (enabled) 14.dp else 0.dp,
                shape = shape,
                ambientColor = p.accent.copy(alpha = 0.45f),
                spotColor = p.accent.copy(alpha = 0.35f)
            )
            .clip(shape)
            .background(
                if (enabled) primaryGradient()
                else Brush.horizontalGradient(listOf(p.inkFaint.copy(alpha = 0.5f), p.inkFaint.copy(alpha = 0.35f)))
            )
            .border(
                BorderStroke(
                    1.dp,
                    Brush.verticalGradient(
                        listOf(
                            if (p.isDark) Color.White.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.30f),
                            Color.Transparent
                        )
                    )
                ),
                shape
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button
            ) {
                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
            .defaultMinSize(minHeight = 50.dp, minWidth = 48.dp)
            .padding(horizontal = 22.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        val contentColor = if (enabled) p.onAccent else p.ink
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            color = contentColor,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Secondary action. Solid standard material, never glass on content. 48 dp tall. */
@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    tint: Color? = null
) {
    val p = Koki.palette
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed && enabled) KokiMotion.PRESS_SCALE else 1f,
        label = "buttonScale"
    )
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticEnabled.current
    val shape = RoundedCornerShape(50)
    val contentColor = when {
        !enabled -> p.inkFaint
        tint != null -> tint
        else -> p.ink
    }
    Row(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        if (p.isDark) p.surfaceRaised else Color.White,
                        if (p.isDark) p.surface else Color(0xFFF4F3ED)
                    )
                )
            )
            .border(BorderStroke(1.dp, p.fieldBorder), shape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button
            ) {
                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
            .defaultMinSize(minHeight = 48.dp, minWidth = 48.dp)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(7.dp))
        }
        Text(
            text = text,
            color = contentColor,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Compact pill used in the floating panel and dense task rows. 48 dp touch target. */
@Composable
fun KokiMiniButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    enabled: Boolean = true
) {
    val p = Koki.palette
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticEnabled.current
    val shape = RoundedCornerShape(50)
    val bg = if (filled) primaryGradient() else Brush.verticalGradient(listOf(p.fieldFill, p.fieldFill))
    Box(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(1.dp, if (filled) Color.Transparent else p.fieldBorder, shape)
            .clickable(enabled = enabled, role = Role.Button) {
                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
            .defaultMinSize(minHeight = 48.dp, minWidth = 48.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (!enabled) p.inkFaint else if (filled) p.onAccent else p.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Circular icon control. It belongs to the floating control layer, so it uses
 * translucent glass with a bright top edge. 48 dp touch target by default.
 */
@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    tint: Color? = null,
    enabled: Boolean = true
) {
    val p = Koki.palette
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed && enabled) 0.92f else 1f, label = "iconScale")
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticEnabled.current
    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .shadow(
                elevation = if (p.isDark) 10.dp else 6.dp,
                shape = CircleShape,
                ambientColor = p.glassShadow,
                spotColor = p.glassShadow
            )
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(p.glassTop, p.glassBottom)))
            .border(
                BorderStroke(
                    1.dp,
                    Brush.verticalGradient(listOf(p.glassBorderTop, p.glassBorderBottom))
                ),
                CircleShape
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClickLabel = contentDescription
            ) {
                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = contentDescription,
            tint = if (enabled) (tint ?: p.ink) else p.inkFaint,
            modifier = Modifier.size(size * 0.46f)
        )
    }
}

/** Selectable filter chip. Selected uses the accent material, 48 dp tall. */
@Composable
fun GlassChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    val p = Koki.palette
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticEnabled.current
    val shape = RoundedCornerShape(50)
    val bg = if (selected) {
        primaryGradient()
    } else {
        Brush.verticalGradient(listOf(p.fieldFill, p.fieldFill))
    }
    Row(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(1.dp, if (selected) Color.Transparent else p.fieldBorder, shape)
            .clickable(role = Role.Button) {
                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
            .defaultMinSize(minHeight = 48.dp)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingIcon != null) {
            Icon(
                leadingIcon,
                contentDescription = null,
                tint = if (selected) p.onAccent else p.inkMuted,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) p.onAccent else p.inkMuted,
            maxLines = 1
        )
    }
}

@Composable
fun KokiSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val p = Koki.palette
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticEnabled.current
    Switch(
        checked = checked,
        onCheckedChange = {
            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onCheckedChange(it)
        },
        modifier = modifier,
        enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedThumbColor = p.onAccent,
            checkedTrackColor = p.accent,
            checkedBorderColor = p.accent,
            uncheckedThumbColor = p.inkMuted,
            uncheckedTrackColor = p.fieldFill,
            uncheckedBorderColor = p.fieldBorder
        )
    )
}
