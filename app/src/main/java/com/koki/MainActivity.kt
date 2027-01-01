package com.koki

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.koki.data.prefs.SettingsRepository
import com.koki.service.CompanionController
import com.koki.ui.components.KokiBackground
import com.koki.ui.components.LocalHapticEnabled
import com.koki.ui.screens.AboutScreen
import com.koki.ui.screens.HistoryScreen
import com.koki.ui.screens.HomeScreen
import com.koki.ui.screens.OnboardingScreen
import com.koki.ui.screens.PermissionCentreScreen
import com.koki.ui.screens.SettingsScreen
import com.koki.ui.screens.TaskDetailScreen
import com.koki.ui.screens.TaskEditorScreen
import com.koki.ui.theme.KokiMotion
import com.koki.ui.theme.KokiTheme
import com.koki.util.PermissionRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

sealed interface PendingRoute {
    data class Detail(val id: Long) : PendingRoute
    data class Editor(val taskId: Long, val shared: String) : PendingRoute
    data object Permissions : PendingRoute
    data object Settings : PendingRoute
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var settings: SettingsRepository
    @Inject lateinit var permissions: PermissionRepository
    @Inject lateinit var companion: CompanionController

    private var pendingRoute by mutableStateOf<PendingRoute?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) handleIntent(intent)
        setContent {
            KokiTheme {
                val onboardingDone by settings.onboardingCompleted.collectAsState(initial = null)
                when (onboardingDone) {
                    null -> KokiBackground {}
                    false -> OnboardingScreen(onDone = {})
                    true -> {
                        val haptic by settings.haptic.collectAsState(initial = true)
                        CompositionLocalProvider(LocalHapticEnabled provides haptic) {
                            KokiNavHost(
                                pendingRoute = pendingRoute,
                                onRouteConsumed = { pendingRoute = null }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        permissions.refresh()
        companion.sync()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val shared = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
            if (shared.isNotEmpty()) {
                pendingRoute = PendingRoute.Editor(taskId = 0L, shared = shared.take(4000))
            }
            intent.action = null
            return
        }
        val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
        if (taskId > 0) {
            pendingRoute = PendingRoute.Detail(taskId)
            intent.removeExtra(EXTRA_TASK_ID)
            return
        }
        when (intent.getStringExtra(EXTRA_OPEN_ROUTE)) {
            ROUTE_PERMISSIONS -> pendingRoute = PendingRoute.Permissions
            ROUTE_SETTINGS -> pendingRoute = PendingRoute.Settings
        }
        intent.removeExtra(EXTRA_OPEN_ROUTE)
    }

    companion object {
        const val ACTION_OPEN_TASK = "com.koki.action.OPEN_TASK"
        const val EXTRA_TASK_ID = "taskId"
        const val EXTRA_OPEN_ROUTE = "openRoute"
        const val ROUTE_PERMISSIONS = "permissions"
        const val ROUTE_SETTINGS = "settings"
    }
}

@Composable
private fun KokiNavHost(pendingRoute: PendingRoute?, onRouteConsumed: () -> Unit) {
    val nav = rememberNavController()

    LaunchedEffect(pendingRoute) {
        when (val route = pendingRoute) {
            is PendingRoute.Detail -> nav.navigate("detail/${route.id}")
            is PendingRoute.Editor -> nav.navigate("editor?taskId=${route.taskId}&shared=${Uri.encode(route.shared)}")
            PendingRoute.Permissions -> nav.navigate("permissions")
            PendingRoute.Settings -> nav.navigate("settings")
            null -> Unit
        }
        if (pendingRoute != null) onRouteConsumed()
    }

    val reducedMotion = KokiMotion.reducedMotion()
    NavHost(
        navController = nav,
        startDestination = "home",
        enterTransition = {
            fadeIn(tween(KokiMotion.SCREEN_FADE_MS)) +
                if (reducedMotion) EnterTransition.None
                else slideInHorizontally(tween(KokiMotion.SCREEN_SLIDE_MS)) { it / 14 }
        },
        exitTransition = { fadeOut(tween(KokiMotion.QUICK_MS)) },
        popEnterTransition = { fadeIn(tween(KokiMotion.SCREEN_FADE_MS)) },
        popExitTransition = {
            fadeOut(tween(KokiMotion.QUICK_MS)) +
                if (reducedMotion) ExitTransition.None
                else slideOutHorizontally(tween(220)) { it / 12 }
        }
    ) {
        composable("home") { HomeScreen(nav) }
        composable(
            route = "editor?taskId={taskId}&shared={shared}",
            arguments = listOf(
                navArgument("taskId") { type = NavType.LongType; defaultValue = -1L },
                navArgument("shared") { type = NavType.StringType; defaultValue = "" }
            )
        ) { TaskEditorScreen(nav) }
        composable(
            route = "detail/{id}",
            arguments = listOf(navArgument("id") { type = NavType.LongType })
        ) { entry -> TaskDetailScreen(nav, entry.arguments?.getLong("id") ?: -1L) }
        composable("settings") { SettingsScreen(nav) }
        composable("history") { HistoryScreen(nav) }
        composable("permissions") { PermissionCentreScreen(nav) }
        composable("about") { AboutScreen(nav) }
    }
}
