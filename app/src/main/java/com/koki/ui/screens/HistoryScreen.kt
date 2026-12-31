package com.koki.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.koki.character.KokiCharacter
import com.koki.character.KokiAvatar
import com.koki.character.KokiCharacter
import com.koki.character.KokiCharacterState
import com.koki.data.local.STATUS_COMPLETED
import com.koki.data.local.Task
import com.koki.ui.components.GlassIconButton
import com.koki.ui.components.GlassPanel
import com.koki.ui.components.KokiBackground
import com.koki.ui.components.KokiTopBar
import com.koki.ui.components.StatusBadge
import com.koki.ui.theme.Koki
import com.koki.ui.viewmodel.TaskViewModel
import com.koki.util.TimeFormat

@Composable
fun HistoryScreen(nav: NavController, vm: TaskViewModel = hiltViewModel()) {
    val p = Koki.palette
    val history by vm.history.collectAsState()
    val active by vm.tasks.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }

    val weekAgo = System.currentTimeMillis() - 7L * 24 * 60 * 60 * 1000
    val completed = history.count { it.status == STATUS_COMPLETED }
    val week = history.count { it.status == STATUS_COMPLETED && it.completedAt >= weekAgo }

    KokiBackground {
        Box(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                KokiTopBar(
                    title = "History",
                    subtitle = "Completed and dismissed tasks",
                    onBack = { nav.popBackStack() }
                )
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 40.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "stats") {
                        GlassPanel(Modifier.fillMaxWidth(), tint = p.accent) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                StatCell("Active", active.size)
                                StatCell("Completed", completed)
                                StatCell("This week", week)
                            }
                        }
                    }
                    if (history.isEmpty()) {
                        item(key = "empty") {
                            GlassPanel(Modifier.fillMaxWidth()) {
                                Column(
                                    Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    KokiAvatar(state = KokiCharacterState.IDLE, size = 108.dp)
                                    Spacer(Modifier.height(6.dp))
                                    Text("No history yet", style = MaterialTheme.typography.titleLarge, color = p.ink)
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "Tasks you complete or dismiss will appear here with your weekly progress.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = p.inkMuted
                                    )
                                }
                            }
                        }
                    } else {
                        items(history, key = { it.id }) { task ->
                            HistoryCard(task = task, onDelete = { vm.delete(task) })
                        }
                    }
                }
            }
            SnackbarHost(
                hostState = snackbar,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(bottom = 16.dp, start = 16.dp, end = 16.dp)
            )
        }
    }
}

@Composable
private fun RowScope.StatCell(label: String, value: Int) {
    val p = Koki.palette
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$value", style = MaterialTheme.typography.headlineMedium, color = p.ink)
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = p.inkMuted)
    }
}

@Composable
private fun HistoryCard(task: Task, onDelete: () -> Unit) {
    val p = Koki.palette
    val completed = task.status == STATUS_COMPLETED
    val tint = if (completed) p.accent else p.inkMuted
    GlassPanel(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        tint = tint,
        contentPadding = PaddingValues(15.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (completed) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    task.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = p.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusBadge(if (completed) "Completed" else "Dismissed", ok = completed, neutral = !completed)
                    Text(
                        TimeFormat.full(if (task.completedAt > 0) task.completedAt else task.updatedAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = p.inkMuted
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    "Was due ${TimeFormat.dueSummary(task.dueAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = p.inkFaint
                )
            }
            Spacer(Modifier.width(8.dp))
            GlassIconButton(
                icon = Icons.Rounded.Delete,
                contentDescription = "Delete from history",
                tint = p.danger,
                size = 36.dp,
                onClick = onDelete
            )
        }
    }
}
