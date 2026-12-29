package com.koki.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.koki.data.local.Task
import com.koki.ui.viewmodel.TaskViewModel
import java.util.Calendar

@Composable
fun CreateTaskScreen(nav: NavController, vm: TaskViewModel = hiltViewModel()) {
    var title by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var dateMillis by remember { mutableStateOf(System.currentTimeMillis() + 3600_000) }
    Scaffold { pad ->
        Column(Modifier.padding(pad).padding(16.dp)) {
            Text("New task", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("What do you need to do?") }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes (optional)") }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            Text("Due: ${formatDue(dateMillis)}")
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        vm.add(Task(title = title.trim(), notes = notes.trim(), dueAt = dateMillis))
                        nav.popBackStack()
                    }
                },
                enabled = title.isNotBlank()
            ) { Text("Save") }
        }
    }
}
