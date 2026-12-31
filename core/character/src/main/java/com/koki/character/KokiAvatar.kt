package com.koki.character

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.sceneview.Scene
import io.github.sceneview.math.Position
import io.github.sceneview.node.CameraNode
import io.github.sceneview.node.ModelNode
import io.github.sceneview.rememberCameraNode
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberModelLoader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Composable
fun KokiAvatar(
    state: KokiCharacterState,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    intensity: Float = 1f,
    onTap: (() -> Unit)? = null,
    // Keep the stable, original Koki renderer as the production default. Filament is opt-in until validated on-device.
    prefer3D: Boolean = false
) {
    val inspection = LocalInspectionMode.current
    if (!prefer3D || inspection) {
        KokiCharacter(state, modifier, size, intensity, onTap)
        return
    }
    Koki3DCharacter(state, modifier, size, intensity, onTap)
}

@Composable
private fun Koki3DCharacter(
    state: KokiCharacterState,
    modifier: Modifier,
    size: Dp,
    intensity: Float,
    onTap: (() -> Unit)?
) {
    val engine = rememberEngine()
    val modelLoader = rememberModelLoader(engine)
    val modelInstance by produceState<io.github.sceneview.model.ModelInstance?>(null, modelLoader) {
        value = runCatching { modelLoader.loadModelInstance("models/koki.glb") }.getOrNull()
    }
    val node = remember(modelInstance) {
        modelInstance?.let {
            ModelNode(it, autoAnimate = false, scaleToUnits = 1.0f, centerOrigin = Position(0f, 0f, 0f))
        }
    }
    // If the model could not be loaded, fall back to the Canvas renderer.
    if (modelInstance == null && node == null) {
        // Give the loader a brief chance before falling back.
        KokiCharacter(state, modifier, size, intensity, onTap)
        return
    }
    if (node == null) {
        KokiCharacter(state, modifier, size, intensity, onTap)
        return
    }

    LaunchedEffect(state, node) {
        node.playingAnimations.keys.toList().forEach { node.stopAnimation(it) }
        node.playAnimation(state.animationName, speed = intensity.coerceIn(0.1f, 2f), loop = true)
    }

    val camera = rememberCameraNode(engine)
    LaunchedEffect(camera) {
        camera.position = Position(0f, 0.15f, 3.2f)
        camera.lookAt(Position(0f, 0f, 0f))
    }

    val scope = remember { CoroutineScope(Dispatchers.Main) }
    val tapModifier = if (onTap != null) {
        Modifier.pointerInput(Unit) {
            detectTapGestures(onTap = { onTap(); scope.launch { } })
        }
    } else Modifier

    Box(modifier.then(tapModifier)) {
        Scene(
            modifier = Modifier.size(size),
            engine = engine,
            modelLoader = modelLoader,
            isOpaque = false,
            cameraNode = camera,
            childNodes = listOf(node)
        )
    }
}