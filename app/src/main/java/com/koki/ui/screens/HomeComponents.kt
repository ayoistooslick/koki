package com.koki.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.koki.character.KokiCharacter
import com.koki.character.KokiAvatar
import com.koki.character.KokiCharacter
import com.koki.character.KokiCharacterState
import com.koki.data.local.RECURRENCE_NONE
import com.koki.data.local.SNOOZE_OPTIONS
import com.koki.data.local.Task
import com.koki.domain.RecurrenceCalculator
import com.koki.ui.components.GlassPanel
import com.koki.ui.components.KokiMiniButton
import com.koki.ui.components.KokiPrimaryButton
import com.koki.ui.components.StatusBadge
import com.koki.ui.theme.Koki
import com.koki.util.PermissionStatus
import com.koki.util.TimeFormat

@Composable
fun categoryColor(category: String): Color {
    val p = Koki.palette
    return when (category) {
        "Work" -> p.accentSecondary
        "Personal" -> p.accentWarm
        "Study" -> Color(0xFF8FA8FF)
        "Health" -> p.accent
        "Errand" -> p.warning
        else -> p.inkMuted
    }
}

@Composable
fun TaskCard(
    task: Task,
    now: Long,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onDone: () -> Unit,
    onSnooze: () -> Unit
) {
    val p = Koki.palette
    val overdue = task.dueAt < now
    val accent = if (overdue) p.danger else categoryColor(task.category)
    GlassPanel(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        tint = accent,
        contentPadding = PaddingValues(16.dp),
        onClick = onClick,
        onClickLabel = "Open ${task.title}"
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                Modifier
                    .padding(top = 6.dp)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    task.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = p.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.AccessTime,
                        contentDescription = null,
                        tint = if (overdue) p.danger else p.inkMuted,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "${TimeFormat.relative(task.dueAt, now)} · ${TimeFormat.dayLabel(task.dueAt, now)}, ${TimeFormat.time(task.dueAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (overdue) p.danger else p.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (task.notes.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        task.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = p.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(9.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusBadge(task.category, neutral = true)
                    if (task.recurrence != RECURRENCE_NONE) {
                        StatusBadge(RecurrenceCalculator.label(task.recurrence, task.recurrenceInterval), ok = true)
                    }
                    if (task.snoozedUntil > 0) StatusBadge("Snoozed", warn = true)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                if (task.recurrence != RECURRENCE_NONE && task.recurrenceInterval > 0)
                    "Repeats · ${TimeFormat.duration(task.snoozeMinutes)} snooze"
                else "Snooze ${TimeFormat.duration(task.snoozeMinutes)}",
                style = MaterialTheme.typography.labelSmall,
                color = p.inkFaint,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            KokiMiniButton(text = "Snooze", onClick = onSnooze)
            KokiMiniButton(text = "Done", onClick = onDone, filled = true)
        }
    }
}

@Composable
fun HomeSectionHeader(title: String, count: Int, color: Color = Koki.palette.inkMuted) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, start = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = color,
            letterSpacing = 1.2.sp
        )
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier
                .clip(RoundedCornerShape(50))
                .background(color.copy(alpha = 0.16f))
                .padding(horizontal = 7.dp, vertical = 2.dp)
        ) {
            Text("$count", style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun EmptyState(onAdd: () -> Unit) {
    val p = Koki.palette
    GlassPanel(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(22.dp)) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            KokiAvatar(state = KokiCharacterState.HAPPY, size = 132.dp)
            Spacer(Modifier.height(6.dp))
            Text("Nothing on your plate", style = MaterialTheme.typography.titleLarge, color = p.ink)
            Spacer(Modifier.height(6.dp))
            Text(
                "Add a task and Koki will stay quietly nearby until it is time to remind you.",
                style = MaterialTheme.typography.bodyMedium,
                color = p.inkMuted
            )
            Spacer(Modifier.height(16.dp))
            KokiPrimaryButton("Add your first task", onAdd)
        }
    }
}

@Composable
fun PermissionBanner(status: PermissionStatus, floatingEnabled: Boolean, onFix: () -> Unit) {
    val p = Koki.palette
    val message: String
    val tint: Color
    when {
        !status.notifications -> {
            message = "Notifications are off. Koki cannot alert you when the app is closed."
            tint = p.danger
        }
        !status.overlay && floatingEnabled -> {
            message = "Companion is paused. Display-over-other-apps access is off."
            tint = p.danger
        }
        !status.exactAlarms -> {
            message = "Exact alarms are off. Reminders still work but may be a few minutes late."
            tint = p.warning
        }
        else -> return
    }
    GlassPanel(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        tint = tint,
        contentPadding = PaddingValues(14.dp),
        onClick = onFix,
        onClickLabel = "Open permissions"
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Rounded.NotificationsOff,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                message,
                style = MaterialTheme.typography.bodySmall,
                color = p.ink,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Text("Fix", style = MaterialTheme.typography.labelLarge, color = tint)
        }
    }
}
