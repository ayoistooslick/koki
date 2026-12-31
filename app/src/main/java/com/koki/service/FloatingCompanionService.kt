package com.koki.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.core.app.ServiceCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.koki.MainActivity
import com.koki.character.KokiCharacter
import com.koki.character.KokiCharacterState
import com.koki.data.local.Task
import com.koki.data.prefs.SettingsRepository
import com.koki.data.repository.TaskRepository
import com.koki.domain.TaskActionCoordinator
import com.koki.ui.theme.KokiTheme
import com.koki.util.GameDetector
import com.koki.util.GameState
import com.koki.util.PermissionChecker
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import kotlin.math.roundToInt

/**
 * Floating companion overlay. Uses real WindowManager windows (character and
 * optional panel) with TYPE_APPLICATION_OVERLAY. The service runs as a
 * low-importance foreground service while the companion is on screen, posts a
 * Hide action notification, and stops itself as soon as it is hidden, when
 * gaming mode turns on or when overlay access is revoked.
 */
@AndroidEntryPoint
class FloatingCompanionService : Service(), LifecycleOwner, SavedStateRegistryOwner {

    @Inject lateinit var settings: SettingsRepository
    @Inject lateinit var repo: TaskRepository
    @Inject lateinit var coordinator: TaskActionCoordinator
    @Inject lateinit var signals: CompanionSignals
    @Inject lateinit var controller: CompanionController
    @Inject lateinit var scheduler: ReminderScheduler
    @Inject lateinit var notifications: NotificationHelper

    private lateinit var windowManager: WindowManager
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateController = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var charView: ComposeView? = null
    private var charParams: WindowManager.LayoutParams? = null
    private var panelView: ComposeView? = null
    private var panelParams: WindowManager.LayoutParams? = null
    private var charAttached = false

    private var charState by mutableStateOf(KokiCharacterState.IDLE)
    private var intensity by mutableStateOf(1f)
    private var panelOpen by mutableStateOf(false)
    private var activeTasks by mutableStateOf<List<Task>>(emptyList())
    private var overlayVisible by mutableStateOf(true)

    private var alertJob: Job? = null
    private var dragging = false
    private var edge = "right"
    private var yFraction = 0.42f

    private val density: Float get() = resources.displayMetrics.density
    private fun dp(value: Int): Int = (value * density).roundToInt()
    private val charWidthPx: Int get() = dp(96)
    private val charHeightPx: Int get() = dp(116)

    override fun onCreate() {
        super.onCreate()
        savedStateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        GameState.gameForeground = false

        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else 0
        try {
            ServiceCompat.startForeground(
                this,
                NotificationHelper.COMPANION_NOTIFICATION_ID,
                notifications.buildCompanionNotification(),
                fgsType
            )
        } catch (_: Exception) {
            stopSelf()
            return
        }

        if (!PermissionChecker.overlayGranted(this)) {
            stopSelf()
            return
        }

        createCharacterWindow()
        controller.markRunning(true)
        observe()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_HIDE) {
            scope.launch {
                settings.setFloatingEnabled(false)
                stopSelf()
            }
            return START_NOT_STICKY
        }
        return START_NOT_STICKY
    }

    private fun setupOwners(view: ComposeView) {
        view.setViewTreeLifecycleOwner(this)
        view.setViewTreeSavedStateRegistryOwner(this)
    }

    private fun screenBounds(): Rect {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            windowManager.currentWindowMetrics.bounds
        } else {
            Rect(0, 0, resources.displayMetrics.widthPixels, resources.displayMetrics.heightPixels)
        }
    }

    private fun createCharacterWindow() {
        val view = ComposeView(this)
        setupOwners(view)
        view.setContent {
            KokiTheme {
                if (overlayVisible) {
                    Box(
                        modifier = Modifier
                            .size(96.dp, 116.dp)
                            .pointerInput(Unit) { detectCharacterGestures() },
                        contentAlignment = Alignment.Center
                    ) {
                        KokiCharacter(state = charState, size = 92.dp, intensity = intensity)
                    }
                }
            }
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 0
            y = dp(160)
        }
        charView = view
        charParams = params
        try {
            windowManager.addView(view, params)
            charAttached = true
        } catch (_: Exception) {
            charView = null
            stopSelf()
            return
        }
        positionCharacter()
    }

    private suspend fun PointerInputScope.detectCharacterGestures() {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            var moved = false
            var total = 0f
            val slop = viewConfiguration.touchSlop
            drag(down.id) { change ->
                val delta = change.positionChange()
                total += kotlin.math.hypot(delta.x.toDouble(), delta.y.toDouble()).toFloat()
                if (!moved && total > slop) {
                    moved = true
                    dragging = true
                    showPanel(false)
                    alertJob?.cancel()
                    charState = KokiCharacterState.DRAGGING
                }
                if (moved) {
                    change.consume()
                    moveCharacterBy(delta.x, delta.y)
                }
            }
            if (moved) {
                dragging = false
                snapCharacterToEdge()
            } else {
                onCharacterTap()
            }
        }
    }

    private fun onCharacterTap() {
        if (!PermissionChecker.overlayGranted(this)) {
            stopSelf()
            return
        }
        alertJob?.cancel()
        if (charState == KokiCharacterState.ALERT || charState == KokiCharacterState.URGENT) {
            charState = KokiCharacterState.CURIOUS
        }
        showPanel(!panelOpen)
    }

    private fun moveCharacterBy(dx: Float, dy: Float) {
        val params = charParams ?: return
        val bounds = screenBounds()
        val minY = dp(24)
        val maxY = (bounds.height() - charHeightPx - dp(72)).coerceAtLeast(minY)
        val maxX = (bounds.width() - charWidthPx).coerceAtLeast(0)
        params.x = (params.x + dx).roundToInt().coerceIn(0, maxX)
        params.y = (params.y + dy).roundToInt().coerceIn(minY, maxY)
        updateCharLayout()
        repositionPanel()
    }

    private fun updateCharLayout() {
        val view = charView ?: return
        val params = charParams ?: return
        if (!charAttached) return
        try {
            windowManager.updateViewLayout(view, params)
        } catch (_: Exception) {
        }
    }

    private fun snapCharacterToEdge() {
        val params = charParams ?: return
        val bounds = screenBounds()
        val margin = dp(8)
        val centerX = params.x + charWidthPx / 2
        val left = centerX < bounds.width() / 2
        edge = if (left) "left" else "right"
        val targetX = if (left) margin else (bounds.width() - charWidthPx - margin).coerceAtLeast(margin)
        val minY = dp(24)
        val maxY = (bounds.height() - charHeightPx - dp(72)).coerceAtLeast(minY)
        val targetY = params.y.coerceIn(minY, maxY)
        params.y = targetY
        val span = (maxY - minY).coerceAtLeast(1)
        yFraction = ((targetY - minY).toFloat() / span).coerceIn(0f, 1f)
        val view = charView
        val startX = params.x
        scope.launch {
            animate(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
            ) { value, _ ->
                params.x = (startX + (targetX - startX) * value).roundToInt()
                if (charView === view) updateCharLayout()
            }
        }
        scope.launch { settings.setCompanionPosition(edge, yFraction) }
        charState = if (alertJob?.isActive == true) charState else KokiCharacterState.IDLE
        repositionPanel()
    }

    private fun positionCharacter() {
        val params = charParams ?: return
        val bounds = screenBounds()
        val margin = dp(8)
        params.x = if (edge == "left") margin else (bounds.width() - charWidthPx - margin).coerceAtLeast(margin)
        val minY = dp(24)
        val maxY = (bounds.height() - charHeightPx - dp(72)).coerceAtLeast(minY)
        params.y = (minY + yFraction * (maxY - minY)).roundToInt().coerceIn(minY, maxY)
        updateCharLayout()
    }

    private fun createPanelWindow() {
        if (panelView != null) return
        val bounds = screenBounds()
        val widthPx = minOf(dp(304), (bounds.width() - dp(112)).coerceAtLeast(dp(220)))
        val cardWidthDp = (widthPx / density).dp
        val view = ComposeView(this)
        setupOwners(view)
        view.setContent {
            KokiTheme {
                if (overlayVisible && panelOpen) {
                    KokiOverlayPanel(
                        tasks = activeTasks,
                        now = System.currentTimeMillis(),
                        cardWidth = cardWidthDp,
                        onDone = { task -> scope.launch { coordinator.complete(task.id) } },
                        onSnooze = { task -> scope.launch { coordinator.snooze(task.id, task.snoozeMinutes) } },
                        onOpen = { taskId -> openApp(taskId) },
                        onClose = { showPanel(false) }
                    )
                }
            }
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
        }
        panelView = view
        panelParams = params
    }

    private fun repositionPanel() {
        val params = panelParams ?: return
        val view = panelView ?: return
        if (!panelOpen || !overlayVisible) return
        val bounds = screenBounds()
        val char = charParams ?: return
        val widthPx = if (view.width > 0) view.width else minOf(dp(304), (bounds.width() - dp(112)).coerceAtLeast(dp(220)))
        val gap = dp(6)
        val x = if (edge == "left") char.x + charWidthPx + gap else char.x - widthPx - gap
        params.x = x.coerceIn(dp(8), (bounds.width() - widthPx - dp(8)).coerceAtLeast(dp(8)))
        params.y = (char.y - dp(18)).coerceIn(dp(24), (bounds.height() - dp(430)).coerceAtLeast(dp(24)))
        try {
            windowManager.updateViewLayout(view, params)
        } catch (_: Exception) {
        }
    }

    private fun showPanel(open: Boolean) {
        if (panelOpen == open) return
        if (open && !overlayVisible) return
        panelOpen = open
        if (open) {
            if (panelView == null) createPanelWindow()
            val view = panelView ?: return
            val params = panelParams ?: return
            repositionPanel()
            try {
                windowManager.addView(view, params)
                scope.launch {
                    delay(60)
                    repositionPanel()
                }
            } catch (_: Exception) {
                panelOpen = false
                panelView = null
                panelParams = null
            }
        } else {
            panelView?.let {
                try {
                    windowManager.removeView(it)
                } catch (_: Exception) {
                }
            }
            panelView = null
            panelParams = null
        }
    }

    private fun openApp(taskId: Long?) {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (taskId != null) putExtra(MainActivity.EXTRA_TASK_ID, taskId)
        }
        try {
            startActivity(intent)
        } catch (_: Exception) {
        }
        showPanel(false)
    }

    private fun observe() {
        // Initial settings
        scope.launch {
            val snap = settings.snapshot()
            edge = snap.companionEdge
            yFraction = snap.companionY
            intensity = snap.animationIntensity / 100f
            positionCharacter()
        }

        scope.launch {
            settings.animationIntensity.collect { intensity = it.coerceIn(0, 100) / 100f }
        }
        scope.launch {
            kotlinx.coroutines.flow.combine(settings.companionEdge, settings.companionY) { e, y -> e to y }
                .distinctUntilChanged()
                .collect { (e, y) ->
                    // Only react to external position changes (for example Reset).
                    // Our own snap save writes the same values and must not cut
                    // the snap animation short.
                    if (!dragging && (e != edge || y != yFraction)) {
                        edge = e
                        yFraction = y
                        positionCharacter()
                        if (panelOpen) {
                            showPanel(false)
                            showPanel(true)
                        }
                    }
                }
        }

        scope.launch {
            repo.observeActive().collect { list ->
                activeTasks = list
            }
        }

        scope.launch {
            signals.events.collect { event ->
                when (event) {
                    is CompanionEvent.Due -> {
                        if (!overlayVisible) return@collect
                        alertJob?.cancel()
                        charState = if (event.urgent) KokiCharacterState.URGENT else KokiCharacterState.ALERT
                        alertJob = scope.launch {
                            delay(if (event.urgent) 12_000 else 8_000)
                            if (charState == KokiCharacterState.ALERT || charState == KokiCharacterState.URGENT) {
                                charState = KokiCharacterState.IDLE
                            }
                        }
                    }
                    is CompanionEvent.Cleared -> {
                        alertJob?.cancel()
                        if (charState == KokiCharacterState.ALERT || charState == KokiCharacterState.URGENT) {
                            charState = KokiCharacterState.IDLE
                        }
                    }
                }
            }
        }

        // Optional, transparent game watch: only runs while the overlay is active.
        scope.launch {
            settings.autoGameDetect.collectLatest { auto ->
                if (!auto) {
                    updateGameForeground(false)
                    return@collectLatest
                }
                while (isActive) {
                    val inGame = withContext(Dispatchers.IO) {
                        GameDetector.isGameInForeground(applicationContext)
                    }
                    updateGameForeground(inGame)
                    delay(12_000)
                }
            }
        }

        // If overlay permission is revoked while running, remove windows and stop.
        scope.launch {
            while (isActive && PermissionChecker.overlayGranted(this@FloatingCompanionService)) {
                delay(1_500)
            }
            if (isActive && !PermissionChecker.overlayGranted(this@FloatingCompanionService)) {
                stopSelf()
            }
        }
    }

    private fun updateGameForeground(inGame: Boolean) {
        if (GameState.gameForeground == inGame && overlayVisible == !inGame) return
        GameState.gameForeground = inGame
        applyOverlayVisibility(!inGame)
        scope.launch(Dispatchers.IO) {
            runCatching { scheduler.rescheduleAll() }
        }
    }

    private fun applyOverlayVisibility(visible: Boolean) {
        if (overlayVisible == visible) return
        overlayVisible = visible
        val view = charView ?: return
        val params = charParams ?: return
        if (!visible) {
            showPanel(false)
            if (charAttached) {
                try {
                    windowManager.removeView(view)
                } catch (_: Exception) {
                }
                charAttached = false
            }
            charState = KokiCharacterState.IDLE
        } else {
            if (!charAttached) {
                try {
                    windowManager.addView(view, params)
                    charAttached = true
                } catch (_: Exception) {
                }
            }
            positionCharacter()
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val wasOpen = panelOpen
        if (wasOpen) showPanel(false)
        // The character window is wrap-content; snap it to the new display size.
        scope.launch {
            delay(80)
            positionCharacter()
            if (wasOpen && overlayVisible) showPanel(true)
        }
    }

    override fun onDestroy() {
        alertJob?.cancel()
        scope.cancel()
        showPanel(false)
        charView?.let {
            try {
                if (charAttached) windowManager.removeView(it)
            } catch (_: Exception) {
            }
        }
        charAttached = false
        charView = null
        charParams = null
        val wasInGame = GameState.gameForeground
        if (wasInGame) {
            GameState.gameForeground = false
        }
        if (wasInGame) {
            // Restore normal reminder plans after leaving game detection.
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                runCatching { scheduler.rescheduleAll() }
            }
        }
        controller.markRunning(false)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        try {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        } catch (_: Exception) {
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_SHOW = "com.koki.action.SHOW_COMPANION"
        const val ACTION_HIDE = "com.koki.action.HIDE_COMPANION"
    }
}
