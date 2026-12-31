package com.koki.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.koki.data.local.STATUS_PENDING
import com.koki.data.local.Task
import com.koki.ui.components.GlassPanel
import com.koki.ui.components.KokiBackground
import com.koki.ui.components.KokiSectionLabel
import com.koki.ui.components.KokiTopBar
import com.koki.ui.theme.Koki
import com.koki.ui.viewmodel.TaskViewModel
import com.koki.util.TimeFormat

@Composable
fun TaskDetailScreen(nav: NavController, id: Long, vm: TaskViewModel = hiltViewModel()) {
    val p = Koki.palette
    val active by vm.tasks.collectAsState()
    val history by vm.history.collectAsState()
    val task: Task? = active.firstOrNull { it.id == id } ?: history.firstOrNull { it.id == id }
    var snoozeFor by remember { mutableStateOf<Task?>(null) }
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        vm.messages.collect { snackbar.showSnackbar(it) }
    }

    KokiBackground {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            KokiTopBar(title = "Task", onBack = { nav.popBackStack() })
            Column(
                Modifier
                    .padding(horizontal = 20.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when {
                    task == null -> {
                        GlassPanel(Modifier.fillMaxWidth()) {
                            KokiSectionLabel("Missing task")
                            Text(
                                "This task is not in Koki any more. It may have been deleted.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = p.inkMuted,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }
                    task.status != STATUS_PENDING -> {
                        GlassPanel(Modifier.fillMaxWidth()) {
                            KokiSectionLabel(if (task.status == "COMPLETED") "Completed" else "Dismissed")
                            Text(task.title, style = MaterialTheme.typography.headlineSmall, color = p.ink)
                            Text(
                                "Due ${TimeFormat.full(task.dueAt)}" + if (task.completedAt > 0) " · ${TimeFormat.full(task.completedAt)}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = p.inkMuted,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                    }
                    else -> {
                        TaskDetailContent(
                            task = task,
                            now = System.currentTimeMillis(),
                            onDone = { vm.complete(task); nav.popBackStack() },
                            onSnooze = { snoozeFor = task },
                            onEdit = { nav.navigate("editor?taskId=${task.id}") },
                            onDismiss = { vm.dismiss(task); nav.popBackStack() },
                            onDelete = { vm.delete(task); nav.popBackStack() }
                        )
                    }
                }
            }
        }
        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(bottom = 84.dp)
        )
    }

    snoozeFor?.let { task ->
        SnoozeSheet(
            task = task,
            onDismiss = { snoozeFor = null },
            onPick = { minutes ->
                vm.snooze(task, minutes)
                snoozeFor = null
            }
        )
    }
}
