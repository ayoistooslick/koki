package com.koki.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import com.koki.character.KokiAvatar
import com.koki.character.KokiCharacterState
import com.koki.data.local.Task
import com.koki.ui.components.GlassIconButton
import com.koki.ui.components.KokiPanel
import com.koki.ui.components.KokiBackground
import com.koki.ui.components.KokiMark
import com.koki.ui.components.KokiMiniButton
import com.koki.ui.components.KokiSectionLabel
import com.koki.ui.components.LocalHapticEnabled
import com.koki.ui.theme.Koki
import com.koki.ui.theme.KokiShapes
import com.koki.ui.viewmodel.TaskViewModel
import com.koki.util.PermissionStatus
import com.koki.util.TimeFormat
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.delay

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(nav: NavController, vm: TaskViewModel = hiltViewModel()) {
    val p = Koki.palette
    val tasks by vm.tasks.collectAsState()
    val history by vm.history.collectAsState()
    val intensity by vm.animationIntensity.collectAsState()
    val haptic by vm.haptic.collectAsState()
    val permissions by vm.permissionStatus.collectAsState()
    val floatingEnabled by vm.floatingEnabled.collectAsState()
    val gaming by vm.gamingMode.collectAsState()
    val companionRunning by vm.companionRunning.collectAsState()

    val snackbar = remember { SnackbarHostState() }
    var detailId by remember { mutableStateOf<Long?>(null) }
    var snoozeFor by remember { mutableStateOf<Task?>(null) }
    val nowState = remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            nowState.longValue = System.currentTimeMillis()
        }
    }
    LaunchedEffect(Unit) {
        vm.messages.collect { snackbar.showSnackbar(it) }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) vm.refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val now = nowState.longValue
    val overdue = tasks.filter { it.dueAt < now }
    val today = tasks.filter { it.dueAt >= now && sameLocalDay(it.dueAt, now) }
    val upcoming = tasks.filter { it.dueAt >= now && !sameLocalDay(it.dueAt, now) }
    val completedToday = history.count {
        it.status == "COMPLETED" && sameLocalDay(it.completedAt, now)
    }
    val nextTask = tasks.minByOrNull { it.dueAt }
    // One shared character state for the app and the floating companion. It is
    // derived from the real task list by KokiStateCoordinator, so both always
    // agree about due and overdue tasks.
    val sharedHeroState by vm.characterState.collectAsState()
    val kokiLines = listOf(
        "Koki is keeping an eye on your day.",
        "One thing at a time. You have got this.",
        "Tap a task to see all of its details.",
        "Snooze gives you more time without losing the task."
    )
    var lineIndex by remember { mutableStateOf(0) }

    androidx.compose.runtime.CompositionLocalProvider(LocalHapticEnabled provides haptic) {
        KokiBackground {
            Box(Modifier.fillMaxSize()) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                ) {
                    HomeTopBar(
                        status = permissions,
                        floatingEnabled = floatingEnabled,
                        gaming = gaming,
                        running = companionRunning,
                        onCompanionClick = {
                            when {
                                gaming -> vm.notify("Gaming mode is on. Turn it off in Settings to show the companion.")
                                !permissions.overlay -> nav.navigate("permissions")
                                else -> vm.setFloating(!floatingEnabled)
                            }
                        },
                        onSettings = { nav.navigate("settings") }
                    )
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 132.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item(key = "greeting") { GreetingHeader(now) }
                        item(key = "day-overview") {
                            DayOverview(open = tasks.size, done = completedToday, overdue = overdue.size)
                        }
                        if (!permissions.coreComplete) {
                            item(key = "permission-banner") {
                                PermissionBanner(
                                    status = permissions,
                                    floatingEnabled = floatingEnabled,
                                    onFix = { nav.navigate("permissions") }
                                )
                            }
                        }
                        item(key = "hero") {
                            HeroPanel(
                                nextTask = nextTask,
                                heroState = sharedHeroState,
                                intensity = intensity / 100f,
                                now = now,
                                onAdd = { nav.navigate("editor") },
                                onOpenTask = { detailId = it.id },
                                onKokiTap = {
                                    vm.interact()
                                    vm.notify(kokiLines[lineIndex % kokiLines.size])
                                    lineIndex++
                                }
                            )
                        }
                        if (tasks.isEmpty()) {
                            item(key = "empty") { EmptyState(onAdd = { nav.navigate("editor") }) }
                        }
                        if (overdue.isNotEmpty()) {
                            item(key = "header-overdue") { HomeSectionHeader("Overdue", overdue.size, p.danger) }
                            items(overdue, key = { "overdue-${it.id}" }) { task ->
                                TaskCard(
                                    task = task,
                                    now = now,
                                    modifier = Modifier.animateItem(),
                                    onClick = { detailId = task.id },
                                    onDone = { vm.complete(task) },
                                    onSnooze = { snoozeFor = task }
                                )
                            }
                        }
                        if (today.isNotEmpty()) {
                            item(key = "header-today") { HomeSectionHeader("Today", today.size, p.accent) }
                            items(today, key = { "today-${it.id}" }) { task ->
                                TaskCard(
                                    task = task,
                                    now = now,
                                    modifier = Modifier.animateItem(),
                                    onClick = { detailId = task.id },
                                    onDone = { vm.complete(task) },
                                    onSnooze = { snoozeFor = task }
                                )
                            }
                        }
                        if (upcoming.isNotEmpty()) {
                            item(key = "header-upcoming") { HomeSectionHeader("Upcoming", upcoming.size) }
                            items(upcoming, key = { "upcoming-${it.id}" }) { task ->
                                TaskCard(
                                    task = task,
                                    now = now,
                                    modifier = Modifier.animateItem(),
                                    onClick = { detailId = task.id },
                                    onDone = { vm.complete(task) },
                                    onSnooze = { snoozeFor = task }
                                )
                            }
                        }
                        if (tasks.isNotEmpty()) {
                            val doneThisWeek = history.count {
                                it.status == "COMPLETED" && it.completedAt >= now - 7 * 24 * 60 * 60 * 1000L
                            }
                            item(key = "footer-stats") {
                                Text(
                                    "$doneThisWeek completed this week · ${history.size} in history",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.inkFaint,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
                BottomDock(
                    onAdd = { nav.navigate("editor") },
                    onHistory = { nav.navigate("history") },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
                SnackbarHost(
                    hostState = snackbar,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 82.dp, start = 16.dp, end = 16.dp)
                )
            }
        }

        val detailTask: Task? = detailId?.let { id ->
            tasks.firstOrNull { it.id == id } ?: history.firstOrNull { it.id == id }
        }
        LaunchedEffect(detailId, detailTask) {
            if (detailId != null && detailTask == null) detailId = null
        }
        if (detailTask != null) {
            TaskDetailSheet(
                task = detailTask,
                now = now,
                onDismiss = { detailId = null },
                onDone = { vm.complete(detailTask); detailId = null },
                onSnooze = { detailId = null; snoozeFor = detailTask },
                onEdit = { detailId = null; nav.navigate("editor?taskId=${detailTask.id}") },
                onDismissTask = { vm.dismiss(detailTask); detailId = null },
                onDelete = { vm.delete(detailTask); detailId = null }
            )
        }
        snoozeFor?.let { task ->
            val live = tasks.firstOrNull { it.id == task.id }
            if (live == null) {
                LaunchedEffect(task.id) { snoozeFor = null }
            } else {
                SnoozeSheet(
                    task = live,
                    onDismiss = { snoozeFor = null },
                    onPick = { minutes ->
                        vm.snooze(live, minutes)
                        snoozeFor = null
                    }
                )
            }
        }
    }
}

private fun sameLocalDay(a: Long, b: Long, zone: ZoneId = ZoneId.systemDefault()): Boolean =
    Instant.ofEpochMilli(a).atZone(zone).toLocalDate() == Instant.ofEpochMilli(b).atZone(zone).toLocalDate()

@Composable
private fun DayOverview(open: Int, done: Int, overdue: Int) {
    val p = Koki.palette
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OverviewMetric(
            modifier = Modifier.weight(1f),
            label = "OPEN",
            value = open.toString(),
            valueColor = p.ink
        )
        OverviewMetric(
            modifier = Modifier.weight(1f),
            label = "DONE TODAY",
            value = done.toString(),
            valueColor = p.accent
        )
        OverviewMetric(
            modifier = Modifier.weight(1f),
            label = "OVERDUE",
            value = overdue.toString(),
            valueColor = if (overdue > 0) p.danger else p.ink
        )
    }
}

@Composable
private fun OverviewMetric(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    valueColor: Color
) {
    KokiPanel(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Text(
            value,
            color = valueColor,
            style = MaterialTheme.typography.headlineSmall
        )
        Spacer(Modifier.height(3.dp))
        Text(
            label,
            color = Koki.palette.inkMuted,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun GreetingHeader(now: Long) {
    val p = Koki.palette
    val hour = remember(now / 60_000) {
        Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).hour
    }
    val greeting = when (hour) {
        in 5..11 -> "Good morning"
        in 12..17 -> "Good afternoon"
        in 18..22 -> "Good evening"
        else -> "Hello, night owl"
    }
    Column(Modifier.padding(top = 14.dp, bottom = 4.dp)) {
        Text(greeting, style = MaterialTheme.typography.displayMedium, color = p.ink)
        Spacer(Modifier.height(3.dp))
        Text(TimeFormat.longDate(now), style = MaterialTheme.typography.bodyMedium, color = p.inkMuted)
    }
}

@Composable
private fun HomeTopBar(
    status: PermissionStatus,
    floatingEnabled: Boolean,
    gaming: Boolean,
    running: Boolean,
    onCompanionClick: () -> Unit,
    onSettings: () -> Unit
) {
    val p = Koki.palette
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        KokiMark(size = 40.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                "KOKI",
                style = MaterialTheme.typography.titleMedium,
                color = p.ink,
                letterSpacing = 4.sp,
                fontWeight = FontWeight.Bold
            )
            Text("A little help with the day", style = MaterialTheme.typography.labelSmall, color = p.inkMuted)
        }
        val dot = when {
            gaming -> p.warning
            !status.overlay -> p.danger
            floatingEnabled && running -> p.accent
            else -> p.inkFaint
        }
        val label = when {
            gaming -> "Gaming"
            !status.overlay -> "Paused"
            floatingEnabled -> "On"
            else -> "Off"
        }
        KokiPanel(
            modifier = Modifier,
            shape = RoundedCornerShape(50),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            onClick = onCompanionClick,
            onClickLabel = "Toggle floating companion",
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.defaultMinSize(minHeight = 32.dp)) {
                Box(
                    Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(dot)
                )
                Spacer(Modifier.width(7.dp))
                Text(label, style = MaterialTheme.typography.labelLarge, color = p.ink)
            }
        }
        Spacer(Modifier.width(8.dp))
        GlassIconButton(icon = Icons.Rounded.Settings, contentDescription = "Settings", onClick = onSettings)
    }
}

@Composable
private fun HeroPanel(
    nextTask: Task?,
    heroState: KokiCharacterState,
    intensity: Float,
    now: Long,
    onAdd: () -> Unit,
    onOpenTask: (Task) -> Unit,
    onKokiTap: () -> Unit
) {
    val p = Koki.palette
    val isOverdue = nextTask != null && nextTask.dueAt < now
    KokiPanel(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(KokiShapes.panel),
        tint = p.accent,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            KokiAvatar(state = heroState, size = 118.dp, intensity = intensity, onTap = onKokiTap)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                KokiSectionLabel(if (nextTask == null) "All clear" else "Next up")
                Spacer(Modifier.height(4.dp))
                Text(
                    nextTask?.title ?: "Nothing due",
                    style = MaterialTheme.typography.titleLarge,
                    color = p.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    if (nextTask == null) "Koki will keep watch." else "${TimeFormat.relative(nextTask.dueAt, now)} · ${TimeFormat.dueSummary(nextTask.dueAt, now)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isOverdue) p.danger else p.inkMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KokiMiniButton(text = "Add task", onClick = onAdd, filled = true)
                    if (nextTask != null) {
                        KokiMiniButton(text = "Details", onClick = { onOpenTask(nextTask) })
                    }
                }
            }
        }
    }
}

@Composable
private fun BottomDock(onAdd: () -> Unit, onHistory: () -> Unit, modifier: Modifier = Modifier) {
    val p = Koki.palette
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(p.surface)
            .border(width = 1.dp, color = p.separator)
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            DockPill(icon = Icons.Rounded.Today, label = "Today", selected = true, onClick = {})
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(p.accent)
                    .clickable(
                        role = Role.Button,
                        onClickLabel = "Add task",
                        onClick = onAdd
                    )
                    .then(Modifier.testTag("add_task")),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Add,
                    contentDescription = "Add task",
                    tint = p.onAccent,
                    modifier = Modifier.size(25.dp)
                )
            }
            DockPill(icon = Icons.Rounded.History, label = "History", selected = false, onClick = onHistory)
        }
    }
}

@Composable
private fun DockPill(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    val p = Koki.palette
    val shape = RoundedCornerShape(50)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) p.accentSoft else Color.Transparent)
            .then(if (selected) Modifier.border(1.dp, p.accent.copy(alpha = 0.35f), shape) else Modifier)
            .clickable(role = Role.Button, onClick = onClick)
            .defaultMinSize(minHeight = 48.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = if (selected) p.accent else p.inkMuted, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) p.ink else p.inkMuted
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskDetailSheet(
    task: Task,
    now: Long,
    onDismiss: () -> Unit,
    onDone: () -> Unit,
    onSnooze: () -> Unit,
    onEdit: () -> Unit,
    onDismissTask: () -> Unit,
    onDelete: () -> Unit
) {
    val p = Koki.palette
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color.Transparent,
        scrimColor = Color.Black.copy(alpha = 0.45f),
        dragHandle = null
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .padding(bottom = 8.dp)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
        ) {
            KokiPanel(modifier = Modifier.fillMaxWidth(), tint = p.accent, shape = RoundedCornerShape(KokiShapes.sheet)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    KokiMark(size = 32.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "TASK",
                        style = MaterialTheme.typography.labelLarge,
                        color = p.ink,
                        letterSpacing = 2.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    GlassIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = "Close task details",
                        onClick = onDismiss
                    )
                }
                Spacer(Modifier.height(12.dp))
                TaskDetailContent(
                    task = task,
                    now = now,
                    onDone = onDone,
                    onSnooze = onSnooze,
                    onEdit = onEdit,
                    onDismiss = onDismissTask,
                    onDelete = onDelete
                )
            }
        }
    }
}
