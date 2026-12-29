package com.koki.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.koki.data.local.Task
import com.koki.ui.viewmodel.TaskViewModel

@Composable
fun HistoryScreen(nav: NavController, vm: TaskViewModel = hiltViewModel()) {
    val tasks by vm.tasks.collectAsState()
    val history = tasks.filter { it.status != "PENDING" }
    Column(Modifier.padding(16.dp)) {
        Text("History", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))
        if (history.isEmpty()) Text("No history yet.")
        else LazyColumn {
            items(history, key = { it.id }) { t ->
                Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Column(Modifier.padding(12.dp)) {
                        Text(t.title, style = MaterialTheme.typography.titleMedium)
                        Text(t.status, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
        TextButton(onClick = { nav.popBackStack() }) { Text("Back") }
    }
}
