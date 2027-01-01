@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.koki.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.IBinder
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.createLifecycleAwareWindowRecomposer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.Dp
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
import com.koki.character.KokiAvatar
import com.koki.character.KokiCharacterState
import com.koki.character.KokiStateController
import com.koki.data.local.Task
import com.koki.data.prefs.SettingsRepository
import com.koki.data.prefs.SettingsSnapshot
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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Owns the floating Koki window and its opaque task panel.
 *
 * Reliability rules:
 *  - one character window and one panel window, attached and detached under
 *    explicit guards, never duplicated;
 *  - the first frame is positioned before attach, at a saved edge or the
 *    default upper-right edge (never the middle of the screen);
 *  - all touch handling is wrapped so a bad gesture cannot kill the app;
 *  - positions are clamped to the safe display frame (system bars and display
 *    cutouts) and restored after rotation or size changes;
 *  - the overlay is hidden (not destroyed) while a game is in front, and the
 *    service stops cleanly when overlay permission is revoked.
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
    @Inject lateinit var stateController: KokiStateController

    private lateinit var windowManager: WindowManager
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateController = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var charView: ComposeView? = null
    private var charParams: WindowManager.LayoutParams? = null
    private var charAttached = false
    private var panelView: ComposeView? = null
    private var panelParams: WindowManager.LayoutParams? = null
    private var panelAttached = false
    private var panelLayoutListener: View.OnLayoutChangeListener? = null

    // Compose state observed by the two ComposeViews.
    private var charState by mutableStateOf(KokiCharacterState.IDLE)
    private var intensity by mutableStateOf(1f)
    private var panelOpen by mutableStateOf(false)
    private var activeTasks by mutableStateOf<List<Task>>(emptyList())
    private var overlayVisible by mutableStateOf(true)
    private var charSizeDp by mutableStateOf(76.dp)
    private var panelNow by mutableLongStateOf(System.currentTimeMillis())
    private var undoTask by mutableStateOf<Task?>(null)
    private var confirmDeleteId by mutableStateOf<Long?>(null)
    private var editingPanel by mutableStateOf(false)

    // Companion position.
    private var anchor = CompanionGeometry.EDGE_RIGHT
    private var fraction = 0.24f
    private var tucked = false
    private var sizePref = "standard"
    private var tuckAtEdge = true
    private var charSizePx = 0

    private var snapJob: Job? = null
    private var bellDebounceJob: Job? = null
    private var undoJob: Job? = null
    private var alertWatchJob: Job? = null

    private var dragging = false
    private var moved = false
    private var downX = 0f
    private var downY = 0f
    private var startX = 0
    private var startY = 0
    private var lastBellAt = 0L

    private var destroyed = false
    private var charOwner: OverlayComposeLifecycle? = null
    private var panelOwner: OverlayComposeLifecycle? = null
    private val arbiter = BellArbiter()
    private val bell = CompanionBell(this)
    private val failureLogged = AtomicBoolean(false)

    private val density: Float get() = resources.displayMetrics.density
    private fun dp(value: Int): Int = (value * density).roundToInt()
    private fun dpFloat(value: Float): Int = (value * density).roundToInt()

    private fun sizeDpFor(pref: String): Int = when (pref) {
        "compact" -> 56
        "large" -> 96
        else -> 76
    }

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
        } catch (error: Throwable) {
            Log.e(TAG, "Could not start companion foreground service", error)
            stopSelf()
            return
        }

        if (!PermissionChecker.overlayGranted(this)) {
            stopSelf()
            return
        }

        bell.prepare()

        scope.launch {
            if (destroyed) return@launch
            val snap = runCatching { settings.snapshot() }.getOrElse { SettingsSnapshot() }
            applySnapshot(snap)
            createCharacterWindow()
            if (destroyed) return@launch
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
            controller.markRunning(true)
            observe()
        }
    }

    private fun applySnapshot(snap: SettingsSnapshot) {
        anchor = CompanionGeometry.normalizeAnchor(snap.companionAnchor)
        fraction = snap.companionY.coerceIn(0f, 1f)
        tucked = snap.companionTucked
        sizePref = snap.companionSize
        tuckAtEdge = snap.companionTuckAtEdge
        intensity = (snap.animationIntensity.coerceIn(0, 100)) / 100f
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_HIDE) {
            scope.launch {
                settings.setFloatingEnabled(false)
                stopSelf()
            }
            return START_NOT_STICKY
        }
        // START_STICKY lets Android recreate the companion after process death;
        // onCreate restores the saved edge and position.
        return START_STICKY
    }

    /**
     * Lifecycle for one overlay ComposeView. Compose's window Recomposer only
     * starts its recomposition loop and frame clock for lifecycle events that
     * arrive after the view attaches, so each overlay view gets its own owner
     * that is driven to CREATED/STARTED/RESUMED right after addView().
     */
    private class OverlayComposeLifecycle : LifecycleOwner, SavedStateRegistryOwner {
        private val registry = LifecycleRegistry(this)
        private val saved = SavedStateRegistryController.create(this)

        override val lifecycle: Lifecycle get() = registry
        override val savedStateRegistry: SavedStateRegistry get() = saved.savedStateRegistry

        fun prepare() {
            saved.performRestore(null)
        }

        fun startCompose() {
            if (registry.currentState == Lifecycle.State.INITIALIZED) {
                registry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
            }
            registry.handleLifecycleEvent(Lifecycle.Event.ON_START)
            registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }

        fun destroy() {
            if (registry.currentState != Lifecycle.State.DESTROYED) {
                registry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
            }
        }
    }

    private fun setupOwners(view: ComposeView, owner: OverlayComposeLifecycle) {
        view.setViewTreeLifecycleOwner(owner)
        view.setViewTreeSavedStateRegistryOwner(owner)
    }

    // ---------------------------------------------------------------------
    // Display frame and insets
    // ---------------------------------------------------------------------

    private fun safeFrame(): CompanionFrame {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val metrics = windowManager.currentWindowMetrics
                val bounds = metrics.bounds
                val insets = metrics.windowInsets.getInsetsIgnoringVisibility(
                    WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
                )
                CompanionGeometry.frame(
                    bounds.width(),
                    bounds.height(),
                    CompanionInsets(insets.left, insets.top, insets.right, insets.bottom)
                )
            } catch (_: Throwable) {
                fallbackFrame()
            }
        } else {
            fallbackFrame()
        }
    }

    private fun fallbackFrame(): CompanionFrame {
        val dm = resources.displayMetrics
        var top = systemDimension("status_bar_height")
        var bottom = systemDimension("navigation_bar_height")
        var left = 0
        var right = 0
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                val cutout = windowManager.defaultDisplay.cutout
                if (cutout != null) {
                    top = max(top, cutout.safeInsetTop)
                    bottom = max(bottom, cutout.safeInsetBottom)
                    left = max(left, cutout.safeInsetLeft)
                    right = max(right, cutout.safeInsetRight)
                }
            } catch (_: Throwable) {
            }
        }
        return CompanionGeometry.frame(
            dm.widthPixels,
            dm.heightPixels,
            CompanionInsets(left, top, right, bottom)
        )
    }

    private fun systemDimension(name: String): Int {
        val id = resources.getIdentifier(name, "dimen", "android")
        return if (id > 0) resources.getDimensionPixelSize(id) else 0
    }

    // ---------------------------------------------------------------------
    // Character window
    // ---------------------------------------------------------------------

    private fun createCharacterWindow() {
        if (charView != null) return
        val fitted = CompanionGeometry.fitCharSize(dp(sizeDpFor(sizePref)), safeFrame())
        charSizePx = fitted
        val sizeDp = (fitted / density).dp
        charSizeDp = sizeDp
        val view = ComposeView(this)
        val owner = OverlayComposeLifecycle()
        owner.prepare()
        setupOwners(view, owner)
        charView = view
        charOwner = owner
        owner.startCompose()
        view.setBackgroundColor(android.graphics.Color.TRANSPARENT)
        // Install a lifecycle-aware window Recomposer and use it as the parent
        // composition context. The automatic WindowRecomposer never resumes for
        // overlay windows, so state writes never recompose without this.
        val charRecomposer = view.createLifecycleAwareWindowRecomposer(
            coroutineContext = kotlinx.coroutines.Dispatchers.Main,
            lifecycle = owner.lifecycle
        )
        view.setParentCompositionContext(charRecomposer)
        view.setContent {
            KokiTheme {
                if (overlayVisible) {
                    Box(
                        modifier = Modifier
                            .size(charSizeDp)
                            .semantics { testTagsAsResourceId = true }
                    ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("floating_companion")
                            .semantics { contentDescription = "Floating Koki companion" }
                            .shadow(14.dp, CircleShape)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        Color(0xF2FFFFFF),
                                        Color(0xD9FFF3DD)
                                    )
                                )
                            )
                            .border(1.5.dp, Color(0x99FFFFFF), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        // The 3D character is framed inside the circle with its
                        // own transparent background, so it stays genuinely
                        // circular in the overlay without SurfaceView clipping.
                        KokiAvatar(
                            state = charState,
                            size = (charSizeDp - 4.dp).coerceAtLeast(32.dp),
                            intensity = intensity,
                            onTap = null,
                            overlay = true
                        )
                    }
                    }
                }
            }
        }
        val params = WindowManager.LayoutParams(
            fitted,
            fitted,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            title = WINDOW_TITLE_COMPANION
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        val frame = safeFrame()
        val margin = CompanionGeometry.marginFor(fitted)
        val pos = CompanionGeometry.placement(anchor, fraction, frame, fitted, fitted, margin, tucked)
        params.x = pos.x
        params.y = pos.y
        charParams = params

        // Single stable touch pipeline on the root ComposeView. Raw screen
        // coordinates keep the gesture stable while the window moves.
        view.setOnTouchListener { _, event ->
            try {
                handleCharacterTouch(event)
            } catch (error: Throwable) {
                if (failureLogged.compareAndSet(false, true)) {
                    Log.e(TAG, "Companion touch handling failed", error)
                }
                resetDragState()
                true
            }
        }

        try {
            windowManager.addView(view, params)
            charAttached = true
            owner.startCompose()
        } catch (error: Throwable) {
            Log.e(TAG, "Unable to attach companion window", error)
            charView = null
            charParams = null
            owner.destroy()
            charOwner = null
            stopSelf()
        }
    }

    private fun resetDragState() {
        dragging = false
        moved = false
        snapJob?.cancel()
        if (stateController.transient.value == KokiCharacterState.DRAGGING) {
            stateController.clearTransient()
        }
    }

    private fun updateCharLayout() {
        val view = charView ?: return
        val params = charParams ?: return
        if (!charAttached) return
        try {
            windowManager.updateViewLayout(view, params)
        } catch (error: Throwable) {
            if (failureLogged.compareAndSet(false, true)) {
                Log.w(TAG, "Companion layout update skipped", error)
            }
        }
    }

    private fun touchSlop(): Float =
        android.view.ViewConfiguration.get(this).scaledTouchSlop.toFloat().coerceAtLeast(8f)

    private fun handleCharacterTouch(event: MotionEvent): Boolean {
        val params = charParams ?: return true
        val frame = safeFrame()
        val cw = charSizePx
        val ch = charSizePx
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                snapJob?.cancel()
                dragging = false
                moved = false
                downX = event.rawX
                downY = event.rawY
                startX = params.x
                startY = params.y
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.rawX - downX
                val dy = event.rawY - downY
                if (!moved && CompanionGeometry.movedEnough(dx, dy, touchSlop())) {
                    moved = true
                    dragging = true
                    if (tucked) {
                        // Pulling a tucked companion restores it under the finger.
                        tucked = false
                        val full = CompanionGeometry.placement(
                            anchor, fraction, frame, cw, ch, CompanionGeometry.marginFor(cw), false
                        )
                        params.x = full.x
                        params.y = full.y
                        startX = full.x
                        startY = full.y
                        downX = event.rawX
                        downY = event.rawY
                        scope.launch { settings.setCompanionTucked(false) }
                    }
                    if (panelOpen) showPanel(false)
                    stateController.setTransient(KokiCharacterState.DRAGGING)
                }
                if (moved) {
                    val targetX = (startX + (event.rawX - downX)).roundToInt()
                    val targetY = (startY + (event.rawY - downY)).roundToInt()
                    val (nx, ny) = CompanionGeometry.clampDrag(targetX, targetY, frame, cw, ch)
                    params.x = nx
                    params.y = ny
                    updateCharLayout()
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (moved) {
                    dragging = false
                    finishDrag(cancelled = event.actionMasked == MotionEvent.ACTION_CANCEL)
                } else {
                    onCharacterTap()
                }
                moved = false
            }
        }
        return true
    }

    private fun finishDrag(cancelled: Boolean) {
        val params = charParams ?: return
        val frame = safeFrame()
        val cw = charSizePx
        val ch = charSizePx
        if (stateController.transient.value == KokiCharacterState.DRAGGING) {
            stateController.clearTransient()
        }
        val margin = CompanionGeometry.marginFor(cw)
        if (cancelled) {
            // Put Koki back at the last persisted spot instead of leaving it mid-screen.
            val restored = CompanionGeometry.placement(anchor, fraction, frame, cw, ch, margin, tucked)
            animateCharacterTo(restored)
            return
        }
        val newAnchor = CompanionGeometry.snapAnchor(
            params.x + cw / 2, params.y + ch / 2, frame, cw, ch
        )
        val newFraction = CompanionGeometry.fractionAlong(newAnchor, params.x, params.y, frame, cw, ch, margin)
        val newTucked = tuckAtEdge && CompanionGeometry.shouldTuck(
            params.x, params.y, frame, cw, ch, newAnchor, dp(3)
        )
        anchor = newAnchor
        fraction = newFraction
        tucked = newTucked
        val target = CompanionGeometry.placement(anchor, fraction, frame, cw, ch, margin, tucked)
        animateCharacterTo(target) {
            persistPlacement()
            if (panelOpen) repositionPanel()
        }
    }

    private fun persistPlacement() {
        val a = anchor
        val f = fraction
        val t = tucked
        scope.launch { settings.setCompanionPlacement(a, f, t) }
    }

    private fun onCharacterTap() {
        if (!PermissionChecker.overlayGranted(this)) {
            stopSelf()
            return
        }
        if (tucked) {
            // A clear way to restore: tapping the visible edge handle brings Koki back.
            tucked = false
            val frame = safeFrame()
            val cw = charSizePx
            val target = CompanionGeometry.placement(
                anchor, fraction, frame, cw, cw, CompanionGeometry.marginFor(cw), false
            )
            animateCharacterTo(target) { persistPlacement() }
            return
        }
        showPanel(!panelOpen)
    }

    private fun tuckCompanion() {
        val frame = safeFrame()
        val cw = charSizePx
        tucked = true
        val target = CompanionGeometry.placement(
            anchor, fraction, frame, cw, cw, CompanionGeometry.marginFor(cw), true
        )
        animateCharacterTo(target) {
            persistPlacement()
            showPanel(false)
        }
    }

    private fun animateCharacterTo(target: CompanionPlacement, onEnd: (() -> Unit)? = null) {
        val params = charParams ?: return
        val view = charView ?: return
        snapJob?.cancel()
        val fromX = params.x
        val fromY = params.y
        if (fromX == target.x && fromY == target.y) {
            onEnd?.invoke()
            return
        }
        snapJob = scope.launch {
            val steps = 10
            for (i in 1..steps) {
                delay(16)
                if (charView !== view || !charAttached || destroyed) return@launch
                val t = i.toFloat() / steps
                val eased = 1f - (1f - t) * (1f - t)
                params.x = (fromX + (target.x - fromX) * eased).roundToInt()
                params.y = (fromY + (target.y - fromY) * eased).roundToInt()
                try {
                    windowManager.updateViewLayout(view, params)
                } catch (_: Throwable) {
                }
            }
            if (charView === view) {
                onEnd?.invoke()
                if (panelOpen) repositionPanel()
            }
        }
    }

    private fun positionCharacter() {
        val params = charParams ?: return
        val frame = safeFrame()
        val fitted = CompanionGeometry.fitCharSize(dp(sizeDpFor(sizePref)), frame)
        if (fitted != charSizePx) {
            charSizePx = fitted
            charSizeDp = (fitted / density).dp
            params.width = fitted
            params.height = fitted
        }
        val margin = CompanionGeometry.marginFor(charSizePx)
        val pos = CompanionGeometry.placement(anchor, fraction, frame, charSizePx, charSizePx, margin, tucked)
        params.x = pos.x
        params.y = pos.y
        updateCharLayout()
    }

    // ---------------------------------------------------------------------
    // Panel window
    // ---------------------------------------------------------------------

    private fun createPanelWindowIfNeeded() {
        if (panelView != null) return
        val view = ComposeView(this)
        val owner = OverlayComposeLifecycle()
        owner.prepare()
        setupOwners(view, owner)
        panelOwner = owner
        owner.startCompose()
        view.setBackgroundColor(android.graphics.Color.TRANSPARENT)
        val panelRecomposer = view.createLifecycleAwareWindowRecomposer(
            coroutineContext = kotlinx.coroutines.Dispatchers.Main,
            lifecycle = owner.lifecycle
        )
        view.setParentCompositionContext(panelRecomposer)
        val cardWidth = 304.dp
        view.setContent {
            KokiTheme {
                if (overlayVisible && panelOpen) {
                    Box(
                        Modifier
                            .padding(8.dp)
                            .semantics { testTagsAsResourceId = true }
                    ) {
                        KokiOverlayPanel(
                            tasks = activeTasks,
                            now = panelNow,
                            cardWidth = cardWidth,
                            maxHeight = 540.dp,
                            undoTask = undoTask,
                            confirmDeleteId = confirmDeleteId,
                            onDone = { task -> scope.launch { coordinator.complete(task.id) } },
                            onSnooze = { task -> scope.launch { coordinator.snooze(task.id, task.snoozeMinutes) } },
                            onDelete = { task -> deleteTaskWithUndo(task) },
                            onAskDelete = { task -> confirmDeleteId = task.id },
                            onDeleteCancel = { confirmDeleteId = null },
                            onDeleteConfirm = { task ->
                                confirmDeleteId = null
                                deleteTaskWithUndo(task)
                            },
                            onUndoDelete = { undoDelete() },
                            onSave = { existing, title, notes, dueAt ->
                                confirmDeleteId = null
                                scope.launch { saveTaskFromPanel(existing, title, notes, dueAt) }
                            },
                            onOpen = { taskId -> openApp(taskId) },
                            onTuck = { tuckCompanion() },
                            onClose = { confirmDeleteId = null; showPanel(false) },
                            onEditorChange = { editable ->
                                editingPanel = editable
                                applyPanelFocus(editable)
                            }
                        )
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
            title = WINDOW_TITLE_PANEL
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        panelView = view
        panelParams = params
        val listener = View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            if (panelOpen && panelAttached) repositionPanel()
        }
        panelLayoutListener = listener
        view.addOnLayoutChangeListener(listener)
    }

    private fun showPanel(open: Boolean) {
        if (panelOpen == open) return
        if (open && (!overlayVisible || destroyed)) return
        if (open) confirmDeleteId = null
        panelOpen = open
        undoJob?.cancel()
        if (!open) undoTask = null
        if (open) {
            if (panelView == null) createPanelWindowIfNeeded()
            val view = panelView ?: run {
                panelOpen = false
                return
            }
            val params = panelParams ?: run {
                panelOpen = false
                return
            }
            if (editingPanel) {
                editingPanel = false
                applyPanelFocus(false)
            }
            positionPanel()
            if (!panelAttached) {
                try {
                    windowManager.addView(view, params)
                    panelAttached = true
                    panelOwner?.startCompose()
                } catch (error: Throwable) {
                    Log.e(TAG, "Unable to attach task panel", error)
                    panelOpen = false
                    return
                }
            }
            view.post {
                if (panelOpen && panelAttached) positionPanel()
            }
        } else {
            editingPanel = false
            val view = panelView
            if (view != null) hideKeyboard(view)
            if (view != null && panelAttached) {
                try {
                    windowManager.removeView(view)
                } catch (_: Throwable) {
                }
                panelAttached = false
            }
            disposePanelView()
        }
    }

    private fun disposePanelView() {
        val view = panelView ?: return
        panelLayoutListener?.let { view.removeOnLayoutChangeListener(it) }
        panelLayoutListener = null
        panelOwner?.destroy()
        panelOwner = null
        panelView = null
        panelParams = null
    }

    private fun applyPanelFocus(editable: Boolean) {
        val view = panelView ?: return
        val params = panelParams ?: return
        if (!panelAttached) return
        val newFlags = if (editable) {
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
        } else {
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
        }
        if (params.flags != newFlags) {
            params.flags = newFlags
            params.softInputMode = if (editable) {
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN or
                    WindowManager.LayoutParams.SOFT_INPUT_STATE_UNSPECIFIED
            } else {
                WindowManager.LayoutParams.SOFT_INPUT_STATE_UNSPECIFIED
            }
            try {
                windowManager.updateViewLayout(view, params)
            } catch (_: Throwable) {
            }
        }
        if (editable) {
            view.post {
                try {
                    view.requestFocus()
                } catch (_: Throwable) {
                }
            }
        } else {
            hideKeyboard(view)
        }
    }

    private fun hideKeyboard(view: View) {
        try {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.hideSoftInputFromWindow(view.windowToken, 0)
        } catch (_: Throwable) {
        }
    }

    private fun repositionPanel() {
        if (panelOpen && panelAttached && overlayVisible) positionPanel()
    }

    /** Places the panel next to the companion, clamped inside the safe frame. */
    private fun positionPanel() {
        val view = panelView ?: return
        val params = panelParams ?: return
        if (!panelOpen || !overlayVisible) return
        val frame = safeFrame()
        val char = charParams ?: return
        val densityNow = density
        val gap = (8 * densityNow).roundToInt()
        val edgeMargin = (CompanionGeometry.marginFor(charSizePx))
        val measuredW = if (view.width > 0) view.width else (320 * densityNow).roundToInt()
        val measuredH = if (view.height > 0) view.height else (420 * densityNow).roundToInt()
        var x: Int
        var y: Int
        when (anchor) {
            CompanionGeometry.EDGE_LEFT -> {
                x = char.x + charSizePx + gap
                y = char.y - gap
            }
            CompanionGeometry.EDGE_TOP -> {
                x = char.x + charSizePx / 2 - measuredW / 2
                y = char.y + charSizePx + gap
            }
            else -> {
                x = char.x - measuredW - gap
                y = char.y - gap
            }
        }
        val minX = frame.left + edgeMargin
        val maxX = (frame.right - measuredW - edgeMargin).coerceAtLeast(minX)
        if (x > maxX) x = maxX
        if (x < minX) x = minX
        val minY = frame.top + edgeMargin
        val maxY = (frame.bottom - measuredH - edgeMargin).coerceAtLeast(minY)
        if (y > maxY) y = maxY
        if (y < minY) y = minY
        if (params.x != x || params.y != y) {
            params.x = x
            params.y = y
            if (panelAttached) {
                try {
                    windowManager.updateViewLayout(view, params)
                } catch (_: Throwable) {
                }
            }
        }
    }

    private fun deleteTaskWithUndo(task: Task) {
        scope.launch {
            coordinator.delete(task.id)
            undoTask = task
            undoJob?.cancel()
            undoJob = scope.launch {
                delay(6000)
                if (undoTask?.id == task.id) undoTask = null
            }
        }
    }

    private fun undoDelete() {
        val task = undoTask ?: return
        undoTask = null
        undoJob?.cancel()
        scope.launch {
            coordinator.addTask(task.copy(id = 0))
        }
    }

    private suspend fun saveTaskFromPanel(existing: Task?, title: String, notes: String, dueAt: Long) {
        if (title.isBlank() || dueAt <= 0) return
        if (existing == null) {
            val snap = settings.snapshot()
            coordinator.addTask(
                Task(
                    title = title,
                    notes = notes,
                    dueAt = dueAt,
                    reminderMinutes = "0",
                    snoozeMinutes = snap.defaultSnooze
                )
            )
        } else {
            coordinator.updateTask(
                existing.copy(
                    title = title,
                    notes = notes,
                    dueAt = dueAt,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    private fun openApp(taskId: Long?) {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (taskId != null) putExtra(MainActivity.EXTRA_TASK_ID, taskId)
        }
        try {
            startActivity(intent)
        } catch (_: Throwable) {
        }
        showPanel(false)
    }

    // ---------------------------------------------------------------------
    // Observers, reminders and lifecycle
    // ---------------------------------------------------------------------

    private fun observe() {
        scope.launch {
            settings.animationIntensity.collect { value ->
                intensity = value.coerceIn(0, 100) / 100f
            }
        }
        scope.launch {
            settings.companionSize.collect { value ->
                if (value != sizePref) {
                    sizePref = value
                    if (charView != null) {
                        positionCharacter()
                        if (panelOpen) repositionPanel()
                    }
                }
            }
        }
        scope.launch {
            combine(
                settings.companionAnchor,
                settings.companionY,
                settings.companionTucked,
                settings.companionTuckAtEdge
            ) { a, y, t, edgeTuck -> Placement(a, y, t, edgeTuck) }
                .distinctUntilChanged()
                .collect { p ->
                    tuckAtEdge = p.tuckAtEdge
                    if (dragging) return@collect
                    val changed = p.anchor != anchor ||
                        abs(p.fraction - fraction) > 0.0001f ||
                        p.tucked != tucked
                    anchor = CompanionGeometry.normalizeAnchor(p.anchor)
                    fraction = p.fraction.coerceIn(0f, 1f)
                    tucked = p.tucked
                    if (changed && charView != null) {
                        val frame = safeFrame()
                        val margin = CompanionGeometry.marginFor(charSizePx)
                        val target = CompanionGeometry.placement(
                            anchor, fraction, frame, charSizePx, charSizePx, margin, tucked
                        )
                        animateCharacterTo(target)
                    }
                }
        }
        scope.launch {
            stateController.state.collect { charState = it }
        }
        scope.launch {
            repo.observeActive().collect { list ->
                activeTasks = list.sortedWith(compareBy<Task> { it.dueAt })
            }
        }
        scope.launch {
            while (isActive && !destroyed) {
                delay(20_000)
                panelNow = System.currentTimeMillis()
            }
        }
        scope.launch {
            signals.events.collect { event ->
                when (event) {
                    is CompanionEvent.Due -> onDueSignal(event)
                    is CompanionEvent.Cleared -> onClearedSignal(event)
                }
            }
        }
        scope.launch {
            settings.autoGameDetect.collectLatest { auto ->
                if (!auto) {
                    updateGameForeground(false)
                    return@collectLatest
                }
                while (isActive && !destroyed) {
                    val inGame = withContext(Dispatchers.IO) {
                        runCatching { GameDetector.isGameInForeground(applicationContext) }.getOrDefault(false)
                    }
                    updateGameForeground(inGame)
                    delay(12_000)
                }
            }
        }
        scope.launch {
            while (isActive && !destroyed && PermissionChecker.overlayGranted(this@FloatingCompanionService)) {
                delay(1_500)
            }
            if (isActive && !destroyed && !PermissionChecker.overlayGranted(this@FloatingCompanionService)) {
                stopSelf()
            }
        }
    }

    private data class Placement(val anchor: String, val fraction: Float, val tucked: Boolean, val tuckAtEdge: Boolean)

    private fun onDueSignal(event: CompanionEvent.Due) {
        if (!overlayVisible || GameState.gameForeground) return
        val startedWindow = arbiter.onDue(event.taskId, event.urgent)
        if (!startedWindow) return
        bellDebounceJob?.cancel()
        bellDebounceJob = scope.launch {
            // Consolidation window: several tasks becoming due together ring once.
            delay(BELL_CONSOLIDATION_MS)
            val now = System.currentTimeMillis()
            val snap = runCatching { settings.snapshot() }.getOrElse { SettingsSnapshot() }
            val decision = arbiter.decide(
                enabled = snap.companionBellEnabled,
                gaming = snap.gamingMode || GameState.gameForeground,
                dndActive = isDndActive(),
                ringerNormal = isRingerNormal(),
                volumePercent = snap.companionBellVolume,
                mode = BellPolicy.modeFromPreference(snap.companionBellPolicy),
                now = now
            )
            if (decision.play) {
                // Keep the due task ids in the arbiter while the alarm is
                // ringing. Complete, snooze, dismiss and delete all emit a
                // Cleared signal; the final one stops the looping bell.
                bell.play(snap.companionBellVolume)
                lastBellAt = now
                arbiter.markPlayed(now)
                // The character's visible alert is the acknowledgement that
                // Koki has reached the user. Keep the alarm to a short ring;
                // task actions can still silence it immediately.
                delay(BELL_RING_WINDOW_MS)
                bell.cancel()
                arbiter.clearPending()
            } else {
                // A suppressed attempt must not pin stale ids and block a
                // later reminder slot after DND, gaming or silent mode ends.
                arbiter.clearPending()
            }
        }
    }

    private fun onClearedSignal(event: CompanionEvent.Cleared) {
        val noneLeft = arbiter.onCleared(event.taskId)
        if (noneLeft) {
            arbiter.clearPending()
            bellDebounceJob?.cancel()
            bell.cancel()
        }
    }

    private fun isDndActive(): Boolean {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        return nm.currentInterruptionFilter != android.app.NotificationManager.INTERRUPTION_FILTER_ALL
    }

    private fun isRingerNormal(): Boolean =
        (getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager).ringerMode ==
            android.media.AudioManager.RINGER_MODE_NORMAL

    private fun updateGameForeground(inGame: Boolean) {
        if (GameState.gameForeground == inGame && overlayVisible == !inGame) return
        GameState.gameForeground = inGame
        applyOverlayVisibility(!inGame)
        scope.launch(Dispatchers.IO) { runCatching { scheduler.rescheduleAll() } }
        if (inGame) {
            arbiter.clearPending()
            bellDebounceJob?.cancel()
            bell.cancel()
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
                } catch (_: Throwable) {
                }
                charAttached = false
            }
            bell.cancel()
        } else {
            if (!charAttached) {
                positionCharacter()
                try {
                    windowManager.addView(view, params)
                    charAttached = true
                } catch (error: Throwable) {
                    Log.e(TAG, "Unable to restore companion window", error)
                }
            }
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val wasOpen = panelOpen
        if (wasOpen) showPanel(false)
        scope.launch {
            delay(90)
            if (destroyed) return@launch
            positionCharacter()
            if (wasOpen && overlayVisible) showPanel(true)
        }
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Keep the companion alive if the user swipes Koki from recents.
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        destroyed = true
        alertWatchJob?.cancel()
        bellDebounceJob?.cancel()
        undoJob?.cancel()
        snapJob?.cancel()
        panelOpen = false
        hideKeyboardSafely()
        panelView?.let { view ->
            panelLayoutListener?.let { view.removeOnLayoutChangeListener(it) }
            if (panelAttached) {
                try {
                    windowManager.removeView(view)
                } catch (_: Throwable) {
                }
            }
        }
        panelAttached = false
        panelLayoutListener = null
        panelOwner?.destroy()
        panelOwner = null
        panelView = null
        panelParams = null
        charView?.let { view ->
            if (charAttached) {
                try {
                    windowManager.removeView(view)
                } catch (_: Throwable) {
                }
            }
        }
        charAttached = false
        charOwner?.destroy()
        charOwner = null
        charView = null
        charParams = null
        scope.cancel()
        val wasInGame = GameState.gameForeground
        if (wasInGame) GameState.gameForeground = false
        if (wasInGame) {
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                runCatching { scheduler.rescheduleAll() }
            }
        }
        bell.release()
        controller.markRunning(false)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        try {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        } catch (_: Throwable) {
        }
        super.onDestroy()
    }

    private fun hideKeyboardSafely() {
        try {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.hideSoftInputFromWindow(panelView?.windowToken, 0)
        } catch (_: Throwable) {
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val TAG = "KokiCompanion"
        const val ACTION_SHOW = "com.koki.action.SHOW_COMPANION"
        const val ACTION_HIDE = "com.koki.action.HIDE_COMPANION"
        const val WINDOW_TITLE_COMPANION = "KokiCompanion"
        const val WINDOW_TITLE_PANEL = "KokiPanel"
        const val BELL_CONSOLIDATION_MS = 320L
        const val BELL_RING_WINDOW_MS = 5_000L
    }
}
