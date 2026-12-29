package com.koki.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.koki.data.local.Task
import com.koki.data.repository.TaskRepository
import com.koki.ui.viewmodel.TaskViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TaskDetailViewModel @Inject constructor(private val repo: TaskRepository) : ViewModel() {
    private val _task = MutableStateFlow<Task?>(null)
    val task = _task.asStateFlow()
    fun load(id: Long) = viewModelScope.launch { _task.value = repo.get(id) }
}

@Composable
fun TaskDetailScreen(nav: NavController, id: Long, vm: TaskDetailViewModel = hiltViewModel()) {
    val task by vm.task.collectAsState()
    LaunchedEffect(id) { vm.load(id) }
    val tvm: TaskViewModel = hiltViewModel() // won't work multiple VMs? ok
    Column(Modifier.padding(16.dp)) {
        Text(task?.title ?: "Loading", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        Text(task?.notes ?: "")
        Spacer(Modifier.height(8.dp))
        if (task != null) Text(formatDue(task!!.dueAt))
        Spacer(Modifier.height(16.dp))
        Row {
            if (task != null) {
                Button(onClick = { tvm.complete(task!!); nav.popBackStack() }) { Text("Done") }
                Spacer(Modifier.width(8.dp))
                Button(onClick = { tvm.snooze(task!!, 10); nav.popBackStack() }) { Text("Snooze") }
            }
            Spacer(Modifier.width(8.dp))
            TextButton(onClick = { nav.popBackStack() }) { Text("Back") }
        }
    }
}
