package com.koki.ui.components

import androidx.compose.animation.core.animateFloatAsState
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

/** Primary action: one confident color, no gradient or glow. */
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
    val shape = RoundedCornerShape(14.dp)

    Row(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(if (enabled) p.accent else p.surfaceSunken)
            .border(1.dp, if (enabled) p.accent else p.panelBorder, shape)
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
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        val contentColor = if (enabled) p.onAccent else p.inkFaint
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            color = contentColor,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Secondary action on a solid surface. */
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
        label = "secondaryScale"
    )
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticEnabled.current
    val shape = RoundedCornerShape(14.dp)
    val contentColor = when {
        !enabled -> p.inkFaint
        tint != null -> tint
        else -> p.ink
    }

    Row(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(p.surfaceRaised)
            .border(1.dp, p.panelBorder, shape)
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

/** Compact action used in task rows; never smaller than 48 dp high. */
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
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                when {
                    !enabled -> p.surfaceSunken
                    filled -> p.accent
                    else -> p.fieldFill
                }
            )
            .border(1.dp, if (filled) p.accent else p.fieldBorder, shape)
            .clickable(enabled = enabled, role = Role.Button) {
                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
            .defaultMinSize(minHeight = 48.dp, minWidth = 48.dp)
            .padding(horizontal = 13.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = when {
                !enabled -> p.inkFaint
                filled -> p.onAccent
                else -> p.ink
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Square native-feeling icon control with a solid hit area and 48 dp target. */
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
    val scale by animateFloatAsState(if (pressed && enabled) 0.94f else 1f, label = "iconScale")
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticEnabled.current
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(p.surfaceRaised)
            .border(1.dp, p.panelBorder, shape)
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
            modifier = Modifier.size(size * 0.44f)
        )
    }
}

/** Selected filters use a pale tonal fill instead of a bright gradient. */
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
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(if (selected) p.accentSoft else p.fieldFill)
            .border(1.dp, if (selected) p.accent.copy(alpha = 0.40f) else p.fieldBorder, shape)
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
                tint = if (selected) p.accent else p.inkMuted,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) p.accent else p.inkMuted,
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
