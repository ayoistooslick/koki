package com.koki.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.koki.data.local.Task
import com.koki.ui.viewmodel.TaskViewModel
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun HomeScreen(nav: NavController, vm: TaskViewModel = hiltViewModel()) {
    val tasks by vm.tasks.collectAsState()
    val now = System.currentTimeMillis()
    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { nav.navigate("create") }) { Text("+") }
        }
    ) { pad ->
        Column(Modifier.padding(pad).padding(16.dp)) {
            Text("Koki", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(8.dp))
            if (tasks.isEmpty()) {
                Text("Nothing on your plate right now. Koki will let you know when something's due.")
            } else {
                LazyColumn {
                    items(tasks, key = { it.id }) { t ->
                        TaskRow(t, now, onDone = { vm.complete(t) }, onSnooze = { vm.snooze(t, 10) }, onClick = { nav.navigate("detail/${t.id}") })
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row {
                TextButton(onClick = { nav.navigate("settings") }) { Text("Settings") }
                TextButton(onClick = { nav.navigate("history") }) { Text("History") }
            }
        }
    }
}

@Composable
fun TaskRow(task: Task, now: Long, onDone: () -> Unit, onSnooze: () -> Unit, onClick: () -> Unit) {
    val overdue = task.dueAt < now && task.status == "PENDING"
    Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(task.title, style = MaterialTheme.typography.titleMedium)
                Text(formatDue(task.dueAt), style = MaterialTheme.typography.bodySmall)
                if (overdue) Text("Overdue", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
            }
            TextButton(onClick = onSnooze) { Text("Snooze") }
            Button(onClick = onDone) { Text("Done") }
        }
    }
}

fun formatDue(ts: Long): String =
    SimpleDateFormat("EEE, MMM d  h:mm a", Locale.getDefault()).format(Date(ts))
