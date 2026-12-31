package com.koki.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.koki.data.local.RECURRENCE_DAILY
import com.koki.data.local.RECURRENCE_MONTHLY
import com.koki.data.local.RECURRENCE_NONE
import com.koki.data.local.RECURRENCE_WEEKLY
import com.koki.data.local.REMINDER_PRESETS
import com.koki.data.local.SNOOZE_OPTIONS
import com.koki.data.local.STATUS_PENDING
import com.koki.data.local.TASK_CATEGORIES
import com.koki.data.local.TASK_RECURRENCES
import com.koki.data.local.Task
import com.koki.domain.RecurrenceCalculator
import com.koki.domain.ReminderPlanner
import com.koki.ui.components.GlassButton
import com.koki.ui.components.GlassChip
import com.koki.ui.components.GlassIconButton
import com.koki.ui.components.GlassPanel
import com.koki.ui.components.KokiBackground
import com.koki.ui.components.KokiMiniButton
import com.koki.ui.components.KokiPrimaryButton
import com.koki.ui.components.KokiSectionLabel
import com.koki.ui.components.KokiTextField
import com.koki.ui.components.KokiTopBar
import com.koki.ui.components.LocalHapticEnabled
import com.koki.ui.theme.Koki
import com.koki.ui.viewmodel.TaskEditorViewModel
import com.koki.util.TimeFormat
import java.time.ZoneId

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskEditorScreen(nav: NavController, vm: TaskEditorViewModel = hiltViewModel()) {
    val p = Koki.palette
    val loaded by vm.loaded.collectAsState()
    val existing by vm.task.collectAsState()
    val defaultSnooze by vm.defaultSnooze.collectAsState()
    val snackbar = remember { SnackbarHostState() }

    var title by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("General") }
    var dueAt by rememberSaveable { mutableLongStateOf(0L) }
    var recurrence by rememberSaveable { mutableStateOf(RECURRENCE_NONE) }
    var recurrenceInterval by rememberSaveable { mutableIntStateOf(1) }
    var offsetsCsv by rememberSaveable { mutableStateOf("0") }
    var snoozeMinutes by rememberSaveable { mutableIntStateOf(10) }
    var customOffset by rememberSaveable { mutableStateOf("") }
    var initialized by rememberSaveable { mutableStateOf(false) }
    var showDate by remember { mutableStateOf(false) }
    var showTime by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val isNew = vm.taskId <= 0

    LaunchedEffect(loaded, defaultSnooze, existing) {
        if (loaded && !initialized) {
            val t = existing
            if (t != null) {
                title = t.title
                notes = t.notes
                category = t.category
                dueAt = t.dueAt
                recurrence = t.recurrence
                recurrenceInterval = t.recurrenceInterval.coerceAtLeast(1)
                offsetsCsv = t.reminderMinutes
                snoozeMinutes = t.snoozeMinutes
                initialized = true
            } else if (vm.taskId <= 0) {
                val shared = vm.sharedText.trim()
                if (shared.isNotEmpty()) {
                    val firstLine = shared.lineSequence().firstOrNull()?.trim().orEmpty()
                    title = firstLine.take(120)
                    if (shared.length > firstLine.length) notes = shared
                }
                dueAt = defaultDueTime(System.currentTimeMillis())
                snoozeMinutes = defaultSnooze
                offsetsCsv = "0"
                initialized = true
            }
        }
    }
    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }
    LaunchedEffect(Unit) { vm.saved.collect { nav.popBackStack() } }

    val now = System.currentTimeMillis()
    val inPast = dueAt > 0 && dueAt < now
    val canSave = title.isNotBlank() && dueAt > 0 && (!isNew || !inPast)
    val offsets = (ReminderPlanner.parseOffsets(offsetsCsv) + 0).distinct()

    fun toggleOffset(minutes: Int) {
        val current = offsets.toMutableSet()
        if (current.contains(minutes)) {
            if (current.size > 1) current.remove(minutes)
        } else {
            current.add(minutes)
        }
        if (current.isEmpty()) current.add(0)
        offsetsCsv = ReminderPlanner.encodeOffsets(current)
    }

    fun buildTask(): Task {
        val ex: Task? = existing
        return Task(
            id = ex?.id ?: 0L,
            title = title.trim(),
            notes = notes.trim(),
            category = category,
            dueAt = dueAt,
            recurrence = recurrence,
            recurrenceInterval = if (recurrence == RECURRENCE_NONE) 1 else recurrenceInterval.coerceAtLeast(1),
            reminderMinutes = ReminderPlanner.encodeOffsets(offsets + 0),
            snoozeMinutes = snoozeMinutes.coerceAtLeast(1),
            status = ex?.status ?: STATUS_PENDING,
            snoozedUntil = if (ex != null && ex.dueAt == dueAt) ex.snoozedUntil else 0L,
            createdAt = ex?.createdAt ?: now,
            updatedAt = now,
            completedAt = ex?.completedAt ?: 0L
        )
    }

    CompositionLocalProvider(LocalHapticEnabled provides true) {
        KokiBackground {
            Box(Modifier.fillMaxSize()) {
                if (!initialized) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                    ) {
                        KokiTopBar(title = if (isNew) "New task" else "Edit task", onBack = { nav.popBackStack() })
                    }
                } else {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                    ) {
                        KokiTopBar(
                            title = if (isNew) "New task" else "Edit task",
                            subtitle = if (isNew) "Tell Koki what to remember" else "Update the details",
                            onBack = { nav.popBackStack() },
                            trailing = {
                                if (existing != null) {
                                    GlassIconButton(
                                        icon = Icons.Rounded.Delete,
                                        contentDescription = "Delete task",
                                        tint = p.danger,
                                        onClick = { confirmDelete = true }
                                    )
                                }
                            }
                        )
                        Column(
                            Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp)
                                .padding(bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // What
                            GlassPanel(modifier = Modifier.fillMaxWidth(), tint = p.accent) {
                                KokiSectionLabel("What")
                                Spacer(Modifier.height(10.dp))
                                KokiTextField(
                                    value = title,
                                    onValueChange = { if (it.length <= 200) title = it },
                                    modifier = Modifier.fillMaxWidth().testTag("editor_title"),
                                    placeholder = "What do you need to do?",
                                    maxLines = 3
                                )
                                Spacer(Modifier.height(10.dp))
                                KokiTextField(
                                    value = notes,
                                    onValueChange = { if (it.length <= 4000) notes = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    placeholder = "Notes (optional)",
                                    minLines = 2,
                                    maxLines = 6
                                )
                            }

                            // When
                            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                                KokiSectionLabel("When")
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    EditorPickerField(
                                        label = "Due date",
                                        value = TimeFormat.date(dueAt),
                                        icon = Icons.Rounded.CalendarMonth,
                                        onClick = { showDate = true },
                                        modifier = Modifier.weight(1f)
                                    )
                                    EditorPickerField(
                                        label = "Due time",
                                        value = TimeFormat.time(dueAt),
                                        icon = Icons.Rounded.AccessTime,
                                        onClick = { showTime = true },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    GlassChip("Today", false, { dueAt = shiftDueDays(dueAt, 0) })
                                    GlassChip("Tomorrow", false, { dueAt = shiftDueDays(dueAt, 1) })
                                    GlassChip("In a week", false, { dueAt = shiftDueDays(dueAt, 7) })
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    if (inPast) "This time is already in the past. Reminders will not fire until you pick a future time."
                                    else "Koki will remind you ${TimeFormat.dueSummary(dueAt, now)}.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (inPast) p.danger else p.inkMuted
                                )
                            }

                            // Details
                            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                                KokiSectionLabel("Category")
                                Spacer(Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TASK_CATEGORIES.forEach { c ->
                                        GlassChip(c, category == c, { category = c })
                                    }
                                }
                                Spacer(Modifier.height(14.dp))
                                KokiSectionLabel("Repeat")
                                Spacer(Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TASK_RECURRENCES.forEach { r ->
                                        GlassChip(recurrenceChipLabel(r), recurrence == r, {
                                            recurrence = r
                                            if (r == RECURRENCE_NONE) recurrenceInterval = 1
                                        })
                                    }
                                }
                                if (recurrence != RECURRENCE_NONE) {
                                    Spacer(Modifier.height(12.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            RecurrenceCalculator.label(recurrence, recurrenceInterval),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = p.ink,
                                            modifier = Modifier.weight(1f)
                                        )
                                        GlassIconButton(
                                            icon = Icons.Rounded.Remove,
                                            contentDescription = "Decrease repeat interval",
                                            onClick = { recurrenceInterval = (recurrenceInterval - 1).coerceAtLeast(1) },
                                            size = 34.dp,
                                            enabled = recurrenceInterval > 1
                                        )
                                        Text(
                                            "$recurrenceInterval",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = p.ink,
                                            modifier = Modifier.padding(horizontal = 10.dp)
                                        )
                                        GlassIconButton(
                                            icon = Icons.Rounded.Add,
                                            contentDescription = "Increase repeat interval",
                                            onClick = { recurrenceInterval = (recurrenceInterval + 1).coerceAtMost(365) },
                                            size = 34.dp
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "When you complete this task, Koki creates the next one automatically.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = p.inkMuted
                                    )
                                }
                            }

                            // Reminders
                            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                                KokiSectionLabel("Reminders")
                                Spacer(Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val allOffsets = (REMINDER_PRESETS + offsets).distinct().sorted()
                                    allOffsets.forEach { m ->
                                        GlassChip(
                                            text = offsetLabel(m),
                                            selected = offsets.contains(m),
                                            onClick = { toggleOffset(m) }
                                        )
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    KokiTextField(
                                        value = customOffset,
                                        onValueChange = { v -> if (v.length <= 5 && v.all { it.isDigit() }) customOffset = v },
                                        modifier = Modifier.weight(1f),
                                        placeholder = "Custom minutes before",
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                                    )
                                    KokiMiniButton(
                                        text = "Add",
                                        onClick = {
                                            val m = customOffset.toIntOrNull()
                                            if (m != null && m in 1..(60 * 24 * 30)) {
                                                if (!offsets.contains(m)) offsetsCsv = ReminderPlanner.encodeOffsets(offsets + m)
                                                customOffset = ""
                                            } else {
                                                vm.notify("Enter minutes between 1 and 43200.")
                                            }
                                        }
                                    )
                                }
                                Spacer(Modifier.height(14.dp))
                                KokiSectionLabel("Snooze length")
                                Spacer(Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    (SNOOZE_OPTIONS + snoozeMinutes).distinct().sorted().forEach { mins ->
                                        GlassChip(
                                            text = TimeFormat.duration(mins),
                                            selected = snoozeMinutes == mins,
                                            onClick = { snoozeMinutes = mins }
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "Used for the Snooze button on this task, in notifications and in the floating panel.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.inkMuted
                                )
                            }
                        }

                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .padding(top = 6.dp, bottom = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GlassButton("Cancel", { nav.popBackStack() })
                            KokiPrimaryButton(
                                text = if (isNew) "Save task" else "Save changes",
                                onClick = { vm.save(buildTask()) },
                                enabled = canSave,
                                icon = Icons.Rounded.Check,
                                modifier = Modifier.weight(1f).testTag("editor_save")
                            )
                        }
                    }
                }
                SnackbarHost(
                    hostState = snackbar,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(bottom = 84.dp)
                )
            }
        }
    }

    if (showDate) {
        KokiDatePickerDialog(
            initialMillis = dueAt,
            onDismiss = { showDate = false },
            onPick = { picked -> dueAt = combinePickedDate(picked, dueAt) }
        )
    }
    if (showTime) {
        KokiTimePickerDialog(
            initialMillis = dueAt,
            onDismiss = { showTime = false },
            onPick = { hour, minute -> dueAt = combinePickedTime(hour, minute, dueAt) }
        )
    }
    if (confirmDelete && existing != null) {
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
                    vm.delete(existing!!)
                }) { Text("Delete", color = p.danger) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel", color = p.inkMuted) }
            }
        )
    }
}

private fun recurrenceChipLabel(recurrence: String): String = when (recurrence) {
    RECURRENCE_DAILY -> "Daily"
    RECURRENCE_WEEKLY -> "Weekly"
    RECURRENCE_MONTHLY -> "Monthly"
    else -> "None"
}

private fun offsetLabel(minutes: Int): String = when {
    minutes == 0 -> "At due time"
    minutes < 60 -> "$minutes min before"
    minutes % 1440 == 0 -> "${minutes / 1440} day${if (minutes / 1440 > 1) "s" else ""} before"
    minutes % 60 == 0 -> "${minutes / 60} hr before"
    else -> "$minutes min before"
}
