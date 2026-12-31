package com.koki.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import com.koki.data.local.RECURRENCE_NONE
import com.koki.data.local.SNOOZE_OPTIONS
import com.koki.data.local.Task
import com.koki.domain.RecurrenceCalculator
import com.koki.domain.ReminderPlanner
import com.koki.ui.components.GlassButton
import com.koki.ui.components.GlassChip
import com.koki.ui.components.GlassDivider
import com.koki.ui.components.GlassIconButton
import com.koki.ui.components.GlassPanel
import com.koki.ui.components.KokiMark
import com.koki.ui.components.KokiPrimaryButton
import com.koki.ui.components.KokiSectionLabel
import com.koki.ui.components.StatusBadge
import com.koki.ui.theme.Koki
import com.koki.util.TimeFormat

@Composable
fun TaskDetailContent(
    task: Task,
    now: Long,
    onDone: () -> Unit,
    onSnooze: () -> Unit,
    onEdit: () -> Unit,
    onDismiss: () -> Unit,
    onDelete: () -> Unit
) {
    val p = Koki.palette
    var confirmDelete by remember(task.id) { mutableStateOf(false) }
    val overdue = task.dueAt < now && task.status == "PENDING"

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column {
            Text(task.title, style = MaterialTheme.typography.headlineMedium, color = p.ink)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                StatusBadge(task.category, neutral = true)
                if (task.recurrence != RECURRENCE_NONE) {
                    StatusBadge(RecurrenceCalculator.label(task.recurrence, task.recurrenceInterval), ok = true)
                }
                if (overdue) StatusBadge("Overdue")
            }
        }

        if (task.notes.isNotBlank()) {
            GlassPanel(modifier = Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
                KokiSectionLabel("Notes")
                Spacer(Modifier.height(6.dp))
                Text(task.notes, style = MaterialTheme.typography.bodyMedium, color = p.ink)
            }
        }

        GlassPanel(modifier = Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
            DetailRow(
                icon = Icons.Rounded.Alarm,
                label = "Due",
                value = "${TimeFormat.full(task.dueAt, zone = java.time.ZoneId.systemDefault())}\n${TimeFormat.relative(task.dueAt, now)}",
                valueColor = if (overdue) p.danger else p.ink
            )
            GlassDivider(Modifier.padding(vertical = 10.dp))
            DetailRow(
                icon = Icons.Rounded.Notifications,
                label = "Reminders",
                value = ReminderPlanner.humanOffsets(task.reminderMinutes).joinToString(" · ")
            )
            GlassDivider(Modifier.padding(vertical = 10.dp))
            DetailRow(
                icon = Icons.Rounded.Snooze,
                label = "Snooze length",
                value = TimeFormat.duration(task.snoozeMinutes)
            )
            if (task.snoozedUntil > 0) {
                GlassDivider(Modifier.padding(vertical = 10.dp))
                DetailRow(
                    icon = Icons.Rounded.Timer,
                    label = "Snoozed until",
                    value = TimeFormat.full(task.snoozedUntil)
                )
            }
            if (task.recurrence != RECURRENCE_NONE) {
                GlassDivider(Modifier.padding(vertical = 10.dp))
                DetailRow(
                    icon = Icons.Rounded.Repeat,
                    label = "Repeat",
                    value = RecurrenceCalculator.label(task.recurrence, task.recurrenceInterval)
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KokiPrimaryButton("Done", onDone, Modifier.weight(1f), icon = Icons.Rounded.Check)
            GlassButton("Snooze", onSnooze, Modifier.weight(1f), icon = Icons.Rounded.Snooze)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GlassButton("Edit", onEdit, Modifier.weight(1f), icon = Icons.Rounded.Edit)
            GlassButton("Dismiss", onDismiss, Modifier.weight(1f), icon = Icons.Rounded.NotificationsOff)
        }
        GlassButton(
            text = "Delete task",
            onClick = { confirmDelete = true },
            modifier = Modifier.fillMaxWidth(),
            icon = Icons.Rounded.Delete,
            tint = p.danger
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = p.backgroundAlt,
            titleContentColor = p.ink,
            textContentColor = p.inkMuted,
            title = { Text("Delete this task?") },
            text = { Text("Koki removes the task and cancels its reminders. This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete()
                }) { Text("Delete", color = p.danger) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel", color = p.inkMuted) }
            }
        )
    }
}

@Composable
private fun DetailRow(icon: ImageVector, label: String, value: String, valueColor: Color? = null) {
    val p = Koki.palette
    Row(verticalAlignment = Alignment.Top) {
        Icon(icon, contentDescription = null, tint = p.accent, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = p.inkMuted)
            Spacer(Modifier.height(2.dp))
            Text(value, style = MaterialTheme.typography.bodyMedium, color = valueColor ?: p.ink)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SnoozeSheet(task: Task, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    val p = Koki.palette
    var selected by remember(task.id) { mutableIntStateOf(task.snoozeMinutes.coerceIn(1, 24 * 60)) }
    val options = (SNOOZE_OPTIONS + task.snoozeMinutes).distinct().sorted()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color.Transparent,
        scrimColor = Color.Black.copy(alpha = 0.45f),
        dragHandle = null
    ) {
        Box(
            Modifier
                .padding(horizontal = 14.dp)
                .padding(bottom = 8.dp)
                .navigationBarsPadding()
        ) {
            GlassPanel(modifier = Modifier.fillMaxWidth(), tint = p.accent) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    KokiMark(size = 32.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Snooze task", style = MaterialTheme.typography.titleLarge, color = p.ink)
                        Text(
                            task.title,
                            style = MaterialTheme.typography.bodySmall,
                            color = p.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    GlassIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = "Close snooze options",
                        onClick = onDismiss,
                        size = 34.dp
                    )
                }
                Spacer(Modifier.height(14.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    options.forEach { mins ->
                        GlassChip(
                            text = TimeFormat.duration(mins),
                            selected = selected == mins,
                            onClick = { selected = mins }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    "Koki cancels the earlier reminders and reminds you again at ${TimeFormat.time(System.currentTimeMillis() + selected * 60_000L)}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = p.inkMuted
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassButton("Cancel", onDismiss, Modifier.weight(1f))
                    KokiPrimaryButton(
                        "Snooze ${TimeFormat.duration(selected)}",
                        { onPick(selected) },
                        Modifier.weight(1f),
                        icon = Icons.Rounded.Snooze
                    )
                }
            }
        }
    }
}
