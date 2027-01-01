package com.koki.service

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.koki.character.KokiAvatar
import com.koki.character.KokiCharacterState
import com.koki.data.local.Task
import com.koki.ui.components.KokiMark
import com.koki.ui.components.KokiPrimaryButton
import com.koki.ui.components.KokiTextField
import com.koki.ui.theme.Koki
import com.koki.util.TimeFormat
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import androidx.compose.foundation.text.KeyboardOptions

private enum class PanelScreen { LIST, EDITOR }

/**
 * Opaque floating task panel. It is a real miniature task manager that talks
 * to the same Room repository and TaskActionCoordinator as the main app:
 * view overdue/upcoming tasks, create, edit, complete, snooze, delete (with
 * confirm and undo), and change due dates and times.
 */
@Composable
fun KokiOverlayPanel(
    tasks: List<Task>,
    now: Long,
    cardWidth: Dp,
    maxHeight: Dp,
    undoTask: Task?,
    onDone: (Task) -> Unit,
    onSnooze: (Task) -> Unit,
    onDelete: (Task) -> Unit,
    onUndoDelete: () -> Unit,
    onSave: (Task?, String, String, Long) -> Unit,
    onOpen: (Long?) -> Unit,
    onTuck: () -> Unit,
    onClose: () -> Unit,
    onEditorChange: (Boolean) -> Unit
) {
    val p = Koki.palette
    val scheme = MaterialTheme.colorScheme
    val view = androidx.compose.ui.platform.LocalView.current
    var screen by remember { mutableStateOf(PanelScreen.LIST) }
    var editingTask by remember { mutableStateOf<Task?>(null) }
    var confirmDeleteId by remember { mutableStateOf<Long?>(null) }

    val editorOpen = screen == PanelScreen.EDITOR
    androidx.compose.runtime.SideEffect {
        android.util.Log.d("KokiOverlay", "panel composed screen=$screen editor=$editorOpen")
    }
    LaunchedEffect(editorOpen) {
        android.util.Log.d("KokiOverlay", "editorOpen effect=$editorOpen")
        onEditorChange(editorOpen)
    }
    DisposableEffect(Unit) { onDispose { onEditorChange(false) } }

    Surface(
        modifier = Modifier
            .width(cardWidth)
            .heightIn(max = maxHeight)
            .testTag("overlay_panel"),
        shape = RoundedCornerShape(28.dp),
        color = p.backgroundAlt,
        contentColor = p.ink,
        tonalElevation = 0.dp,
        shadowElevation = 20.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, p.glassBorderTop.copy(alpha = 0.35f))
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                KokiMark(size = 30.dp)
                Spacer(Modifier.width(9.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "KOKI",
                        style = MaterialTheme.typography.labelLarge,
                        color = p.ink,
                        letterSpacing = 2.sp,
                        fontWeight = FontWeight.Bold
                    )
                    val overdue = tasks.count { it.dueAt < now }
                    Text(
                        when {
                            tasks.isEmpty() -> "All clear"
                            overdue > 0 && tasks.size > 1 -> "$overdue overdue · ${tasks.size} tasks"
                            overdue > 0 -> "1 overdue task"
                            tasks.size == 1 -> "1 task waiting"
                            else -> "${tasks.size} tasks waiting"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (overdue > 0) p.danger else p.inkMuted
                    )
                }
                PanelIconButton(
                    icon = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Tuck companion to edge",
                    onClick = onTuck,
                    size = 48.dp
                )
                Spacer(Modifier.width(4.dp))
                PanelIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close task panel",
                    onClick = onClose,
                    size = 48.dp
                )
            }
            Spacer(Modifier.height(10.dp))

            if (screen == PanelScreen.EDITOR) {
                OverlayTaskEditor(
                    existing = editingTask,
                    now = now,
                    onCancel = {
                        screen = PanelScreen.LIST
                        editingTask = null
                    },
                    onSave = { title, notes, dueAt ->
                        onSave(editingTask, title, notes, dueAt)
                        screen = PanelScreen.LIST
                        editingTask = null
                    }
                )
            } else {
                Column(
                    Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (tasks.isEmpty()) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(scheme.surfaceContainerHigh)
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            KokiAvatar(
                                state = KokiCharacterState.HAPPY,
                                size = 52.dp,
                                intensity = 0.7f,
                                prefer3D = false
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "Nothing due. Add a task and Koki will remember it.",
                                style = MaterialTheme.typography.bodySmall,
                                color = p.inkMuted
                            )
                        }
                    }
                    tasks.forEach { task ->
                        OverlayTaskRow(
                            task = task,
                            now = now,
                            confirmingDelete = confirmDeleteId == task.id,
                            onDone = { onDone(task) },
                            onSnooze = { onSnooze(task) },
                            onEdit = {
                                editingTask = task
                                confirmDeleteId = null
                                screen = PanelScreen.EDITOR
                            },
                            onDeleteAsk = {
                                android.util.Log.d("KokiOverlay", "delete ask clicked task=$task.id")
                                confirmDeleteId = task.id
                                view.post { view.invalidate() }
                            },
                            onDeleteCancel = { confirmDeleteId = null },
                            onDeleteConfirm = {
                                confirmDeleteId = null
                                onDelete(task)
                            }
                        )
                    }
                }

                if (undoTask != null) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(scheme.surfaceContainerHighest)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Deleted ${undoTask.title}",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        PanelTextButton(text = "Undo", onClick = onUndoDelete, icon = Icons.Rounded.Undo)
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    KokiPrimaryButton(
                        text = "Add task",
                        onClick = {
                            editingTask = null
                            confirmDeleteId = null
                            screen = PanelScreen.EDITOR
                            android.util.Log.d("KokiOverlay", "add clicked, screen set")
                        },
                        icon = Icons.Rounded.Add,
                        modifier = Modifier.weight(1f).testTag("overlay_add_task")
                    )
                    PanelIconButton(
                        icon = Icons.Rounded.OpenInNew,
                        contentDescription = "Open Koki app",
                        onClick = { onOpen(tasks.firstOrNull()?.id) },
                        size = 46.dp
                    )
                }
            }
        }
    }
}

@Composable
private fun OverlayTaskRow(
    task: Task,
    now: Long,
    confirmingDelete: Boolean,
    onDone: () -> Unit,
    onSnooze: () -> Unit,
    onEdit: () -> Unit,
    onDeleteAsk: () -> Unit,
    onDeleteCancel: () -> Unit,
    onDeleteConfirm: () -> Unit
) {
    val p = Koki.palette
    val scheme = MaterialTheme.colorScheme
    val overdue = task.dueAt < now
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(scheme.surfaceContainerHigh)
            .border(1.dp, if (overdue) p.danger.copy(alpha = 0.45f) else p.fieldBorder, RoundedCornerShape(18.dp))
            .padding(horizontal = 11.dp, vertical = 9.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (overdue) p.danger else p.accent)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                task.title,
                style = MaterialTheme.typography.titleSmall,
                color = p.ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(3.dp))
        Text(
            "${TimeFormat.relative(task.dueAt, now)} · ${TimeFormat.dayLabel(task.dueAt, now)}, ${TimeFormat.time(task.dueAt)}",
            style = MaterialTheme.typography.bodySmall,
            color = if (overdue) p.danger else p.inkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(7.dp))
        if (confirmingDelete) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "Delete this task?",
                    style = MaterialTheme.typography.bodySmall,
                    color = p.danger,
                    modifier = Modifier.weight(1f)
                )
                PanelTextButton(text = "Cancel", onClick = onDeleteCancel)
                PanelTextButton(text = "Delete", onClick = onDeleteConfirm, danger = true)
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                PanelAction(
                    icon = Icons.Rounded.Check,
                    label = "Done",
                    contentDescription = "Complete ${task.title}",
                    filled = true,
                    onClick = onDone,
                    modifier = Modifier.weight(1f)
                )
                PanelAction(
                    icon = Icons.Rounded.Snooze,
                    label = TimeFormat.duration(task.snoozeMinutes),
                    contentDescription = "Snooze ${task.title} for ${TimeFormat.duration(task.snoozeMinutes)}",
                    onClick = onSnooze,
                    modifier = Modifier.weight(1f)
                )
                PanelIconButton(
                    icon = Icons.Rounded.Edit,
                    contentDescription = "Edit ${task.title}",
                    onClick = onEdit,
                    size = 48.dp
                )
                PanelIconButton(
                    icon = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete ${task.title}",
                    onClick = onDeleteAsk,
                    size = 48.dp,
                    tint = p.danger
                )
            }
        }
    }
}

@Composable
private fun OverlayTaskEditor(
    existing: Task?,
    now: Long,
    onCancel: () -> Unit,
    onSave: (String, String, Long) -> Unit
) {
    val p = Koki.palette
    val scheme = MaterialTheme.colorScheme
    val zone = remember { ZoneId.systemDefault() }
    var title by remember(existing?.id) { mutableStateOf(existing?.title ?: "") }
    var notes by remember(existing?.id) { mutableStateOf(existing?.notes ?: "") }
    var dueAt by remember(existing?.id) {
        mutableLongStateOf(existing?.dueAt ?: defaultOverlayDue(System.currentTimeMillis(), zone))
    }
    val titleFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val isNew = existing == null
    val valid = title.isNotBlank() && (if (isNew) dueAt > now else dueAt > 0)

    LaunchedEffect(Unit) {
        try {
            titleFocus.requestFocus()
        } catch (_: Exception) {
        }
    }

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            if (isNew) "New task" else "Edit task",
            style = MaterialTheme.typography.titleSmall,
            color = p.ink
        )
        KokiTextField(
            value = title,
            onValueChange = { if (it.length <= 200) title = it },
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(titleFocus)
                .testTag("overlay_title"),
            placeholder = "What do you need to do?",
            singleLine = false,
            maxLines = 2,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done)
        )
        KokiTextField(
            value = notes,
            onValueChange = { if (it.length <= 1000) notes = it },
            modifier = Modifier.fillMaxWidth().testTag("overlay_notes"),
            placeholder = "Notes (optional)",
            singleLine = true,
            maxLines = 1
        )

        Text("Due date", style = MaterialTheme.typography.labelMedium, color = p.inkMuted)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OverlayChip("Today", onClick = { dueAt = withDate(dueAt, now, 0, zone) })
            OverlayChip("Tomorrow", onClick = { dueAt = withDate(dueAt, now, 1, zone) })
            OverlayChip("In a week", onClick = { dueAt = withDate(dueAt, now, 7, zone) })
        }
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(scheme.surfaceContainerHigh)
                .padding(horizontal = 6.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            PanelIconButton(
                icon = Icons.Rounded.KeyboardArrowDown,
                contentDescription = "Previous day",
                onClick = { dueAt = adjustDays(dueAt, -1, zone) },
                size = 36.dp
            )
            Text(
                TimeFormat.dayLabel(dueAt, now, zone),
                style = MaterialTheme.typography.labelLarge,
                color = p.ink,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            PanelIconButton(
                icon = Icons.Rounded.KeyboardArrowUp,
                contentDescription = "Next day",
                onClick = { dueAt = adjustDays(dueAt, 1, zone) },
                size = 36.dp
            )
        }

        Text("Due time", style = MaterialTheme.typography.labelMedium, color = p.inkMuted)
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(scheme.surfaceContainerHigh)
                .padding(horizontal = 6.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            PanelTextButton(text = "-1h", onClick = { dueAt = adjustMinutes(dueAt, -60, zone) })
            PanelTextButton(text = "-15m", onClick = { dueAt = adjustMinutes(dueAt, -15, zone) })
            Text(
                TimeFormat.time(dueAt, zone),
                style = MaterialTheme.typography.titleSmall,
                color = p.ink,
                modifier = Modifier.weight(1f),
                maxLines = 1
            )
            PanelTextButton(text = "+15m", onClick = { dueAt = adjustMinutes(dueAt, 15, zone) })
            PanelTextButton(text = "+1h", onClick = { dueAt = adjustMinutes(dueAt, 60, zone) })
        }
        Text(
            when {
                isNew && dueAt <= now -> "Pick a time in the future so the reminder can fire."
                else -> "Koki will remind you ${TimeFormat.dueSummary(dueAt, now, zone)}."
            },
            style = MaterialTheme.typography.bodySmall,
            color = if (isNew && dueAt <= now) p.danger else p.inkMuted
        )
        Spacer(Modifier.height(2.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            PanelTextButton(text = "Cancel", onClick = {
                keyboard?.hide()
                onCancel()
            })
            KokiPrimaryButton(
                text = if (isNew) "Save task" else "Save changes",
                onClick = {
                    keyboard?.hide()
                    onSave(title.trim(), notes.trim(), dueAt)
                },
                enabled = valid,
                icon = Icons.Rounded.Check,
                modifier = Modifier.weight(1f).testTag("overlay_save_task")
            )
        }
    }
}

@Composable
private fun OverlayChip(text: String, onClick: () -> Unit) {
    val p = Koki.palette
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .border(1.dp, p.fieldBorder, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .defaultMinSize(minHeight = 48.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = p.ink, maxLines = 1)
    }
}

@Composable
private fun PanelIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    size: Dp = 48.dp,
    tint: Color? = null
) {
    val p = Koki.palette
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .clickable(onClickLabel = contentDescription, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = contentDescription,
            tint = tint ?: p.ink,
            modifier = Modifier.size(size * 0.52f)
        )
    }
}

@Composable
private fun PanelTextButton(text: String, onClick: () -> Unit, icon: ImageVector? = null, danger: Boolean = false) {
    val p = Koki.palette
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .defaultMinSize(minHeight = 48.dp)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = if (danger) p.danger else p.accent, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
        }
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = if (danger) p.danger else p.accent,
            maxLines = 1
        )
    }
}

@Composable
private fun PanelAction(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false
) {
    val p = Koki.palette
    val bg = if (filled) p.accent else MaterialTheme.colorScheme.surfaceContainerHighest
    val fg = if (filled) p.onAccent else p.ink
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .clickable(onClickLabel = contentDescription, onClick = onClick)
            .defaultMinSize(minHeight = 48.dp)
            .padding(horizontal = 8.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = fg, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

internal fun defaultOverlayDue(now: Long, zone: ZoneId): Long {
    val base = Instant.ofEpochMilli(now).atZone(zone).plusHours(1)
    val minutes = (base.minute / 15) * 15
    val rounded = base.withMinute(minutes).withSecond(0).withNano(0)
    return (if (rounded.isBefore(base)) rounded.plusMinutes(15) else rounded).toInstant().toEpochMilli()
}

internal fun adjustMinutes(millis: Long, minutes: Int, zone: ZoneId): Long =
    Instant.ofEpochMilli(millis).atZone(zone).plusMinutes(minutes.toLong()).toInstant().toEpochMilli()

internal fun adjustDays(millis: Long, days: Int, zone: ZoneId): Long =
    Instant.ofEpochMilli(millis).atZone(zone).plusDays(days.toLong()).toInstant().toEpochMilli()

internal fun withDate(currentDue: Long, now: Long, daysFromToday: Int, zone: ZoneId): Long {
    val current = Instant.ofEpochMilli(currentDue).atZone(zone)
    val targetDate = Instant.ofEpochMilli(now).atZone(zone).toLocalDate().plusDays(daysFromToday.toLong())
    var result = targetDate.atTime(current.toLocalTime()).atZone(zone)
    // Keep quick picks useful: if Today's chosen time already passed, move one hour ahead.
    if (daysFromToday == 0 && result.toInstant().toEpochMilli() <= now) {
        result = Instant.ofEpochMilli(now).atZone(zone).plusHours(1).truncatedTo(ChronoUnit.MINUTES)
    }
    return result.toInstant().toEpochMilli()
}

@Suppress("unused")
private fun ZonedDateTime.sameMinute(other: ZonedDateTime): Boolean =
    truncatedTo(ChronoUnit.MINUTES) == other.truncatedTo(ChronoUnit.MINUTES)
