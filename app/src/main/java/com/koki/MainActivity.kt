package com.koki

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.koki.ui.screens.*
import com.koki.ui.theme.KokiTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @javax.inject.Inject lateinit var repo: com.koki.data.repository.TaskRepository
    @javax.inject.Inject lateinit var scheduler: com.koki.service.ReminderScheduler
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val shared = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!shared.isNullOrBlank()) {
                kotlinx.coroutines.runBlocking {
                    val id = repo.add(com.koki.data.local.Task(title = shared.trim(), dueAt = System.currentTimeMillis() + 3600_000))
                    scheduler.schedule(repo.get(id)!!)
                }
            }
        }
        val taskId = intent.getLongExtra("taskId", -1L)
        setContent {
            KokiTheme {
                val nav = rememberNavController()
                LaunchedEffect(taskId) {
                    if (taskId > 0) nav.navigate("detail/$taskId")
                }
                Scaffold { pad ->
                    NavHost(navController = nav, startDestination = "home", modifier = Modifier.padding(pad)) {
                        composable("home") { HomeScreen(nav) }
                        composable("create") { CreateTaskScreen(nav) }
                        composable("settings") { SettingsScreen(nav) }
                        composable("history") { HistoryScreen(nav) }
                        composable("detail/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { b ->
                            TaskDetailScreen(nav, b.arguments!!.getLong("id"))
                        }
                    }
                }
            }
        }
    }
}
