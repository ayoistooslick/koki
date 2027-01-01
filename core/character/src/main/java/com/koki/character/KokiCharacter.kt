package com.koki.character

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Koki, the original Koki companion. Drawn with Compose Canvas so the character
 * has no licence restrictions, no paid dependency and scales to every density.
 *
 * All expression and motion live in this composable. The rest of the app only
 * depends on [KokiCharacterState], so the renderer can be replaced later
 * (for example by a Rive animation) without touching app logic.
 */
@Composable
fun KokiCharacter(
    state: KokiCharacterState,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    intensity: Float = 1f,
    onTap: (() -> Unit)? = null
) {
    val motion = intensity.coerceIn(0f, 1f)
    val transition = updateTransition(state, label = "kokiPose")
    val pose = spring<Float>(dampingRatio = 0.52f, stiffness = Spring.StiffnessMediumLow)

    val lift by transition.animateFloat(transitionSpec = { pose }, label = "lift") { s ->
        when (s) {
            KokiCharacterState.IDLE -> 0f
            KokiCharacterState.CURIOUS -> -2f
            KokiCharacterState.HAPPY -> -7f
            KokiCharacterState.COMPLETED -> -12f
            KokiCharacterState.ALERT -> -9f
            KokiCharacterState.URGENT -> -11f
            KokiCharacterState.ANGRY -> -4f
            KokiCharacterState.SLEEP -> 5f
            KokiCharacterState.SAD -> 6f
            KokiCharacterState.THINKING -> -2f
            KokiCharacterState.GREETING -> -6f
            KokiCharacterState.DRAGGING -> -1f
        }
    }
    val tilt by transition.animateFloat(transitionSpec = { pose }, label = "tilt") { s ->
        when (s) {
            KokiCharacterState.CURIOUS -> -8f
            KokiCharacterState.THINKING -> 6f
            KokiCharacterState.ANGRY -> 10f
            KokiCharacterState.SAD -> -5f
            KokiCharacterState.SLEEP -> 9f
            KokiCharacterState.DRAGGING -> 4f
            else -> 0f
        }
    }
    val bodyScaleX by transition.animateFloat(transitionSpec = { pose }, label = "scaleX") { s ->
        when (s) {
            KokiCharacterState.DRAGGING -> 1.06f
            KokiCharacterState.HAPPY -> 1.03f
            KokiCharacterState.COMPLETED -> 1.04f
            KokiCharacterState.URGENT -> 0.98f
            KokiCharacterState.ANGRY -> 0.95f
            KokiCharacterState.SLEEP -> 1.03f
            else -> 1f
        }
    }
    val bodyScaleY by transition.animateFloat(transitionSpec = { pose }, label = "scaleY") { s ->
        when (s) {
            KokiCharacterState.DRAGGING -> 0.94f
            KokiCharacterState.HAPPY -> 1.04f
            KokiCharacterState.URGENT -> 1.03f
            KokiCharacterState.ANGRY -> 1.06f
            KokiCharacterState.SLEEP -> 0.97f
            KokiCharacterState.SAD -> 0.97f
            KokiCharacterState.COMPLETED -> 1.06f
            else -> 1f
        }
    }
    val armRaise by transition.animateFloat(transitionSpec = { pose }, label = "arm") { s ->
        when (s) {
            KokiCharacterState.HAPPY -> 1f
            KokiCharacterState.GREETING -> 1f
            KokiCharacterState.ALERT, KokiCharacterState.URGENT -> 0.5f
            KokiCharacterState.SAD -> -0.3f
            KokiCharacterState.ANGRY -> 0.4f
            KokiCharacterState.DRAGGING -> 0.8f
            KokiCharacterState.COMPLETED -> 1f
            else -> 0f
        }
    }
    val mouthCurve by transition.animateFloat(transitionSpec = { pose }, label = "mouth") { s ->
        when (s) {
            KokiCharacterState.HAPPY -> 1f
            KokiCharacterState.COMPLETED -> 1.1f
            KokiCharacterState.ALERT -> 0.7f
            KokiCharacterState.URGENT -> 1f
            KokiCharacterState.ANGRY -> -0.9f
            KokiCharacterState.SAD -> -0.7f
            KokiCharacterState.THINKING -> 0.1f
            KokiCharacterState.CURIOUS -> 0.4f
            KokiCharacterState.DRAGGING -> 0.6f
            else -> 0f
        }
    }
    val eyeScale by transition.animateFloat(transitionSpec = { pose }, label = "eyes") { s ->
        when (s) {
            KokiCharacterState.HAPPY -> 1.05f
            KokiCharacterState.URGENT -> 1.12f
            KokiCharacterState.ANGRY -> 0.85f
            KokiCharacterState.ALERT -> 1.1f
            KokiCharacterState.COMPLETED -> 1.08f
            KokiCharacterState.CURIOUS -> 1.06f
            KokiCharacterState.SLEEP -> 0.1f
            else -> 1f
        }
    }
    val brow by transition.animateFloat(transitionSpec = { pose }, label = "brow") { s ->
        when (s) {
            KokiCharacterState.ALERT, KokiCharacterState.URGENT -> 1f
            KokiCharacterState.ANGRY -> -1.2f
            KokiCharacterState.SAD -> -0.8f
            KokiCharacterState.CURIOUS, KokiCharacterState.THINKING -> 0.5f
            else -> 0f
        }
    }
    val happyEyes by transition.animateFloat(transitionSpec = { pose }, label = "happyEyes") { s ->
        if (s == KokiCharacterState.HAPPY || s == KokiCharacterState.GREETING || s == KokiCharacterState.COMPLETED || s == KokiCharacterState.SLEEP) 1f else 0f
    }
    val lookX by transition.animateFloat(transitionSpec = { pose }, label = "lookX") { s ->
        when (s) {
            KokiCharacterState.CURIOUS -> 0.35f
            KokiCharacterState.THINKING -> 0.2f
            else -> 0f
        }
    }
    val lookY by transition.animateFloat(transitionSpec = { pose }, label = "lookY") { s ->
        when (s) {
            KokiCharacterState.THINKING -> -0.35f
            KokiCharacterState.CURIOUS -> -0.1f
            KokiCharacterState.SLEEP -> 0.3f
            else -> 0f
        }
    }

    val infinite = rememberInfiniteTransition(label = "kokiLoop")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3600, easing = LinearEasing), RepeatMode.Restart),
        label = "phase"
    )
    val blink by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 4300
                1f at 0
                1f at 3980
                0.06f at 4050
                0.06f at 4120
                1f at 4200
                1f at 4300
            }
        ),
        label = "blink"
    )

    val pulse = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val tapModifier = if (onTap != null) {
        Modifier.pointerInput(Unit) {
            detectTapGestures(onTap = {
                onTap()
                scope.launch {
                    pulse.snapTo(1f)
                    pulse.animateTo(0f, tween(260, easing = EaseInOutSine))
                }
            })
        }
    } else Modifier

    Canvas(
        modifier
            .then(tapModifier)
            .semantics { contentDescription = "Koki companion, ${state.name.lowercase()}" }
            .size(size)
    ) {
        val u = this.size.minDimension / 100f
        val cx = this.size.width / 2f
        val baseCy = this.size.height * 0.53f
        val time = phase * 2f * PI.toFloat()
        val loop = sin(time)

        val bounce = when (state) {
            KokiCharacterState.HAPPY -> -abs(sin(time * 2f)) * 4.5f
            KokiCharacterState.GREETING -> -abs(sin(time * 2.2f)) * 3.5f
            KokiCharacterState.SLEEP -> 0f
            KokiCharacterState.ALERT -> -abs(sin(time * 2.4f)) * 7.5f
            KokiCharacterState.URGENT -> -abs(sin(time * 2.8f)) * 10.5f
            else -> loop * 1.1f
        } * motion
        val shake = when (state) {
            KokiCharacterState.ALERT -> sin(time * 6f) * 2.1f
            KokiCharacterState.URGENT -> sin(time * 8f) * 3.1f
            KokiCharacterState.ANGRY -> sin(time * 9f) * 1.6f
            else -> 0f
        } * motion

        val cy = baseCy - lift * (0.35f + 0.65f * motion) * u + (bounce + tapSquashLift(pulse.value)) * u
        val tiltDeg = tilt * (0.4f + 0.6f * motion) +
            if (state == KokiCharacterState.DRAGGING) sin(time * 5f) * 3f * motion else 0f
        val sx = bodyScaleX * (1f - pulse.value * 0.07f) * (1f + loop * 0.012f * motion)
        val sy = bodyScaleY * (1f + pulse.value * 0.04f) * (1f + loop * 0.018f * motion)

        // Ground shadow, softened when Koki lifts up.
        val shadowAlpha = (0.24f - abs(bounce) * 0.012f).coerceIn(0.08f, 0.28f)
        drawOval(
            color = Color(0x14101828).copy(alpha = shadowAlpha),
            topLeft = Offset(cx - (24f + bounce * 0.5f) * u, baseCy + 31f * u),
            size = Size((48f + bounce) * u, 9f * u)
        )

        val wave = if (state == KokiCharacterState.GREETING) sin(time * 6f) * 16f * motion else 0f
        val flail = if (state == KokiCharacterState.DRAGGING) sin(time * 7f) * 12f * motion else 0f
        val browLeft = brow * (if (state == KokiCharacterState.CURIOUS) 1.2f else 1f)
        val browRight = if (state == KokiCharacterState.CURIOUS) 0.15f else brow

        withTransform({
            translate(cx + shake * u, cy)
            rotate(tiltDeg, pivot = Offset.Zero)
            scale(sx, sy, pivot = Offset.Zero)
        }) {
            drawKokiLegs(u)
            drawKokiArms(u, armRaise, wave, flail)
            drawKokiBody(u)
            drawKokiLeaves(u, time, motion, state)
            drawKokiFace(
                u = u,
                state = state,
                eyeScale = eyeScale,
                blink = blink,
                happyEyes = happyEyes,
                lookX = lookX,
                lookY = lookY,
                browLeft = browLeft,
                browRight = browRight,
                mouthCurve = mouthCurve,
                time = time,
                motion = motion
            )
        }

        // Signals drawn upright around the character.
        when (state) {
            KokiCharacterState.ALERT -> {
                drawAlertRings(cx, cy, u, phase, motion, urgent = false)
                drawComicImpact(cx, cy, u, phase, motion, urgent = false)
            }
            KokiCharacterState.URGENT -> {
                drawAlertRings(cx, cy, u, phase, motion, urgent = true)
                drawComicImpact(cx, cy, u, phase, motion, urgent = true)
            }
            KokiCharacterState.ANGRY -> {
                drawAlertRings(cx, cy, u, phase, motion, urgent = true)
                drawComicImpact(cx, cy, u, phase, motion, urgent = true)
            }
            KokiCharacterState.SLEEP -> drawSleepZs(cx, cy, u, phase, motion)
            KokiCharacterState.THINKING -> drawThoughtDots(cx, cy, u, phase, motion)
            KokiCharacterState.HAPPY, KokiCharacterState.GREETING, KokiCharacterState.COMPLETED -> drawSparkles(cx, cy, u, phase, motion)
            else -> Unit
        }
        if (state == KokiCharacterState.ALERT || state == KokiCharacterState.URGENT || state == KokiCharacterState.ANGRY) {
            drawExclamation(cx + 23f * u, cy - 35f * u, u, urgent = state == KokiCharacterState.URGENT || state == KokiCharacterState.ANGRY, phase = phase, motion = motion)
        }
        if (state == KokiCharacterState.DRAGGING) {
            drawSweatDrop(cx - 21f * u, cy - 22f * u, u, phase, motion)
        }
    }
}

private fun DrawScope.drawComicImpact(
    cx: Float,
    cy: Float,
    u: Float,
    phase: Float,
    motion: Float,
    urgent: Boolean
) {
    if (motion <= 0.02f) return
    val count = if (urgent) 10 else 8
    val inner = if (urgent) 35f else 38f
    val outer = if (urgent) 49f else 45f
    val ink = Color(0xFF25312B)
    val signal = Color(0xFF7EBE4A)
    for (index in 0 until count) {
        val angle = (index * 2f * PI.toFloat() / count) - PI.toFloat() / 2f
        val pulse = 1f + sin(phase * 2f * PI.toFloat() + index * 0.8f) * 0.08f * motion
        val start = Offset(
            cx + cos(angle) * inner * u,
            cy + sin(angle) * inner * u
        )
        val end = Offset(
            cx + cos(angle) * outer * pulse * u,
            cy + sin(angle) * outer * pulse * u
        )
        drawLine(
            color = ink,
            start = start,
            end = end,
            strokeWidth = (if (urgent) 2.8f else 2.2f) * u,
            cap = StrokeCap.Round
        )
        if (index % 2 == 0) {
            drawCircle(
                color = signal,
                radius = 1.35f * u,
                center = Offset(end.x, end.y)
            )
        }
    }
}

private fun tapSquashLift(value: Float): Float = value * 2.4f

private fun DrawScope.drawKokiLegs(u: Float) {
    val cream = Color(0xFFEAC99E)
    val edge = Color(0xFF25312B)
    drawOval(color = cream, topLeft = Offset(-19f * u, 24f * u), size = Size(14f * u, 8.5f * u))
    drawOval(color = edge, topLeft = Offset(-19f * u, 24f * u), size = Size(14f * u, 8.5f * u), style = Stroke(2.0f * u))
    drawOval(color = cream, topLeft = Offset(5f * u, 24f * u), size = Size(14f * u, 8.5f * u))
    drawOval(color = edge, topLeft = Offset(5f * u, 24f * u), size = Size(14f * u, 8.5f * u), style = Stroke(1.2f * u))
}

private fun DrawScope.drawKokiArms(u: Float, raise: Float, wave: Float, flail: Float) {
    val fill = Brush.verticalGradient(listOf(Color(0xFFF9E3C1), Color(0xFFE9C598)))
    // Left arm
    withTransform({
        translate(-26f * u, 3f * u)
        rotate(-raise * 72f + flail, pivot = Offset.Zero)
    }) {
        drawOval(fill, topLeft = Offset(-8f * u, -4.5f * u), size = Size(13f * u, 9f * u))
        drawOval(Color(0x55A9785E), topLeft = Offset(-8f * u, -4.5f * u), size = Size(13f * u, 9f * u), style = Stroke(1.2f * u))
    }
    // Right arm
    withTransform({
        translate(26f * u, 3f * u)
        rotate(raise * 72f + wave - flail, pivot = Offset.Zero)
    }) {
        drawOval(fill, topLeft = Offset(-5f * u, -4.5f * u), size = Size(13f * u, 9f * u))
        drawOval(Color(0x55A9785E), topLeft = Offset(-5f * u, -4.5f * u), size = Size(13f * u, 9f * u), style = Stroke(1.2f * u))
    }
}

private fun DrawScope.drawKokiBody(u: Float) {
    val body = Path().apply {
        moveTo(0f, -31f * u)
        cubicTo(18f * u, -31f * u, 29f * u, -18f * u, 29f * u, 0f)
        cubicTo(29f * u, 19f * u, 18f * u, 31f * u, 0f, 31f * u)
        cubicTo(-18f * u, 31f * u, -29f * u, 19f * u, -29f * u, 0f)
        cubicTo(-29f * u, -18f * u, -18f * u, -31f * u, 0f, -31f * u)
        close()
    }
    drawPath(
        path = body,
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFFAF0), Color(0xFFF6DDB8), Color(0xFFE2B88A)),
            center = Offset(-9f * u, -12f * u),
            radius = 44f * u
        )
    )
    drawPath(body, color = Color(0xFF25312B), style = Stroke(width = 2.4f * u))
    // Rim light on the upper-left.
    drawArc(
        color = Color(0x99FFFFFF),
        startAngle = 200f,
        sweepAngle = 62f,
        useCenter = false,
        topLeft = Offset(-26f * u, -28f * u),
        size = Size(52f * u, 56f * u),
        style = Stroke(width = 1.5f * u, cap = StrokeCap.Round)
    )
    // Belly warmth.
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x33FFF3DD), Color(0x00FFF3DD)),
            center = Offset(0f, 5f * u),
            radius = 18f * u
        ),
        topLeft = Offset(-16f * u, -2f * u),
        size = Size(32f * u, 26f * u)
    )
    // Cheeks.
    drawCircle(Color(0x99F07F70), radius = 4.2f * u, center = Offset(-18.5f * u, 9f * u))
    drawCircle(Color(0x55F08C74), radius = 4.2f * u, center = Offset(18.5f * u, 9f * u))
}

private fun DrawScope.drawKokiLeaves(u: Float, time: Float, motion: Float, state: KokiCharacterState) {
    val sway = sin(time * 1.6f) * 5f * motion
    val perk = when (state) {
        KokiCharacterState.ALERT, KokiCharacterState.URGENT -> 6f
        KokiCharacterState.HAPPY, KokiCharacterState.GREETING -> 4f
        KokiCharacterState.SAD, KokiCharacterState.SLEEP -> -9f
        else -> 0f
    }
    drawLeaf(-5f * u, -28f * u, -30f - perk + sway, 17f * u, 7.5f * u)
    drawLeaf(5f * u, -28f * u, 30f + perk - sway, 17f * u, 7.5f * u)
    // Small stem bud.
    drawCircle(Color(0xFF9BE06A), radius = 2.6f * u, center = Offset(0f, -29f * u))
}

private fun DrawScope.drawLeaf(baseX: Float, baseY: Float, angle: Float, length: Float, width: Float) {
    withTransform({
        translate(baseX, baseY)
        rotate(angle, pivot = Offset.Zero)
    }) {
        val leaf = Path().apply {
            moveTo(0f, 0f)
            cubicTo(width, -length * 0.45f, width * 0.7f, -length * 0.9f, 0f, -length)
            cubicTo(-width * 0.7f, -length * 0.9f, -width, -length * 0.45f, 0f, 0f)
            close()
        }
        drawPath(
            path = leaf,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFD4FB8A), Color(0xFF7CD97C)),
                start = Offset(0f, -length),
                end = Offset(0f, 0f)
            )
        )
        drawPath(leaf, color = Color(0xFF25312B), style = Stroke(width = length * 0.105f))
        drawLine(
            color = Color(0xFF47744A),
            start = Offset(0f, -length * 0.15f),
            end = Offset(0f, -length * 0.82f),
            strokeWidth = length * 0.085f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawKokiFace(
    u: Float,
    state: KokiCharacterState,
    eyeScale: Float,
    blink: Float,
    happyEyes: Float,
    lookX: Float,
    lookY: Float,
    browLeft: Float,
    browRight: Float,
    mouthCurve: Float,
    time: Float,
    motion: Float
) {
    val dark = Color(0xFF22332F)
    val eyeY = -3f * u
    val eyes = listOf(-11f * u, 11f * u)

    if (happyEyes > 0.5f) {
        // Happy closed arcs: ^ ^
        for (ex in eyes) {
            drawArc(
                color = dark,
                startAngle = 200f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(ex - 5.5f * u, eyeY - 2f * u),
                size = Size(11f * u, 8.5f * u),
                style = Stroke(width = 2.4f * u, cap = StrokeCap.Round)
            )
        }
        if (state == KokiCharacterState.SLEEP) {
            // Closed eyelids curve downward.
            drawOval(Color(0x44F4D7AE), topLeft = Offset(eyes[0] - 6f * u, eyeY - 1f * u), size = Size(12f * u, 4f * u))
        }
    } else {
        val blinkAmt = (eyeScale * blink).coerceIn(0.05f, 1.3f)
        for (ex in eyes) {
            val eh = 13f * u * blinkAmt
            val top = eyeY - eh / 2f + lookY * 3f * u
            drawOval(color = dark, topLeft = Offset(ex - 4.6f * u, top), size = Size(9.2f * u, eh))
            if (blinkAmt > 0.35f) {
                drawCircle(
                    color = Color.White,
                    radius = 2.3f * u * (0.4f + 0.6f * blinkAmt),
                    center = Offset(ex - 1.4f * u + lookX * 2.6f * u, eyeY - eh * 0.2f + lookY * 2.2f * u)
                )
                drawCircle(
                    color = Color(0xCCFFFFFF),
                    radius = 1f * u * blinkAmt,
                    center = Offset(ex + 1.9f * u + lookX * 2.6f * u, eyeY + eh * 0.16f + lookY * 2.2f * u)
                )
            }
        }
    }

    // Eyebrows.
    if (abs(browLeft) > 0.02f) {
        drawLine(
            color = dark.copy(alpha = 0.8f),
            start = Offset(-16f * u, (-12.5f - browLeft * 3.2f) * u),
            end = Offset(-7f * u, (-13.4f + browLeft * 1.6f) * u),
            strokeWidth = 1.8f * u,
            cap = StrokeCap.Round
        )
    }
    if (abs(browRight) > 0.02f) {
        drawLine(
            color = dark.copy(alpha = 0.8f),
            start = Offset(7f * u, (-13.4f + browRight * 1.6f) * u),
            end = Offset(16f * u, (-12.5f - browRight * 3.2f) * u),
            strokeWidth = 1.8f * u,
            cap = StrokeCap.Round
        )
    }

    // Mouth.
    val mouthY = 11f * u
    val mouth = Color(0xFF7A4A40)
    when {
        mouthCurve > 0.15f -> {
            val w = (11f + 4f * mouthCurve) * u
            val h = (4f + 8f * mouthCurve) * u
            drawOval(color = mouth, topLeft = Offset(-w / 2f, mouthY - 1f * u), size = Size(w, h))
            // Tongue
            drawOval(
                color = Color(0xFFF08C80),
                topLeft = Offset(-w * 0.26f, mouthY + h * 0.42f),
                size = Size(w * 0.52f, h * 0.5f)
            )
            // Lower lip highlight
            drawArc(
                color = Color(0x99FFF1D9),
                startAngle = 20f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(-w / 2f, mouthY - 1f * u),
                size = Size(w, h),
                style = Stroke(width = 1.2f * u, cap = StrokeCap.Round)
            )
        }
        mouthCurve < -0.15f -> {
            drawArc(
                color = mouth,
                startAngle = 195f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(-6.5f * u, mouthY + 1f * u),
                size = Size(13f * u, 7f * u),
                style = Stroke(width = 2f * u, cap = StrokeCap.Round)
            )
        }
        state == KokiCharacterState.THINKING -> {
            drawLine(
                color = mouth,
                start = Offset(-4.5f * u, mouthY + 2f * u),
                end = Offset(4.5f * u, mouthY + 1.2f * u),
                strokeWidth = 2f * u,
                cap = StrokeCap.Round
            )
        }
        else -> {
            val quirk = sin(time * 2f) * 0.4f * motion
            drawArc(
                color = mouth,
                startAngle = 25f + quirk * 6f,
                sweepAngle = 130f,
                useCenter = false,
                topLeft = Offset(-6f * u, mouthY - 2f * u),
                size = Size(12f * u, 7.5f * u),
                style = Stroke(width = 2f * u, cap = StrokeCap.Round)
            )
        }
    }
}

private fun DrawScope.drawAlertRings(cx: Float, cy: Float, u: Float, phase: Float, motion: Float, urgent: Boolean) {
    val color = if (urgent) Color(0xFFFF7A6B) else Color(0xFFB8F36B)
    val maxAlpha = 0.35f + 0.65f * motion
    val base = (if (urgent) 33f else 34f) * u
    for (i in 0..1) {
        val p = (phase + i * 0.5f) % 1f
        drawCircle(
            color = color.copy(alpha = (1f - p) * maxAlpha * 0.75f),
            radius = base + p * (if (urgent) 14f else 9f) * u,
            center = Offset(cx, cy),
            style = Stroke(width = (if (urgent) 2.4f else 1.8f) * u)
        )
    }
}

private fun DrawScope.drawExclamation(x: Float, y: Float, u: Float, urgent: Boolean, phase: Float, motion: Float) {
    val bg = if (urgent) Color(0xFFFF7A6B) else Color(0xFFB8F36B)
    val pulse = 1f + sin(phase * 2f * PI.toFloat() * 2f) * 0.06f * motion
    drawCircle(color = bg, radius = 8.5f * u * pulse, center = Offset(x, y))
    drawCircle(color = Color(0x44FFFFFF), radius = 6.5f * u * pulse, center = Offset(x - 1.5f * u, y - 1.5f * u))
    val ink = Color(0xFF1A241F)
    drawRoundRect(
        color = ink,
        topLeft = Offset(x - 1.5f * u, y - 5f * u),
        size = Size(3f * u, 6f * u),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(1.5f * u)
    )
    drawCircle(color = ink, radius = 1.7f * u, center = Offset(x, y + 4f * u))
}

private fun DrawScope.drawSleepZs(cx: Float, cy: Float, u: Float, phase: Float, motion: Float) {
    for (k in 0..2) {
        val p = ((phase + k / 3f) % 1f)
        val alpha = (sin(p * PI.toFloat()).coerceAtLeast(0f)) * (0.35f + 0.65f * motion)
        if (alpha <= 0.01f) continue
        val x = cx + (18f + k * 4f + p * 10f) * u
        val y = cy - (30f + p * 16f) * u
        val s = (3.6f + p * 3.2f + k * 0.4f) * u
        val col = Color(0xFFA9C4FF).copy(alpha = alpha)
        val w = 1.8f * u
        drawLine(col, Offset(x - s, y - s), Offset(x + s, y - s), w, StrokeCap.Round)
        drawLine(col, Offset(x + s, y - s), Offset(x - s, y + s), w, StrokeCap.Round)
        drawLine(col, Offset(x - s, y + s), Offset(x + s, y + s), w, StrokeCap.Round)
    }
}

private fun DrawScope.drawThoughtDots(cx: Float, cy: Float, u: Float, phase: Float, motion: Float) {
    for (k in 0..2) {
        val p = (phase * 2f + k * 0.22f) % 1f
        val alpha = (0.3f + 0.7f * sin(p * PI.toFloat())) * (0.4f + 0.6f * motion)
        val r = (1.8f + k * 0.9f) * u
        drawCircle(
            color = Color(0xFFDCE7FF).copy(alpha = alpha.coerceIn(0.1f, 0.9f)),
            radius = r,
            center = Offset(cx + (20f + k * 6f) * u, cy - (24f + k * 7f) * u)
        )
    }
}

private fun DrawScope.drawSparkles(cx: Float, cy: Float, u: Float, phase: Float, motion: Float) {
    val pts = listOf(
        Triple(-34f, -24f, Color(0xFFB8F36B)),
        Triple(34f, -20f, Color(0xFF5EEAD4)),
        Triple(31f, 16f, Color(0xFFFFC46B))
    )
    pts.forEachIndexed { i, (dx, dy, col) ->
        val p = (phase * 2f + i * 0.33f) % 1f
        val scale = sin(p * PI.toFloat()).coerceAtLeast(0f)
        if (scale < 0.05f) return@forEachIndexed
        val alpha = (0.25f + 0.75f * motion) * scale
        val x = cx + dx * u
        val y = cy + (dy - 3f * sin(p * PI.toFloat())) * u
        val s = (2.2f + 2f * scale) * u
        val c = col.copy(alpha = alpha)
        drawLine(c, Offset(x - s, y), Offset(x + s, y), 1.4f * u, StrokeCap.Round)
        drawLine(c, Offset(x, y - s), Offset(x, y + s), 1.4f * u, StrokeCap.Round)
    }
}

private fun DrawScope.drawSweatDrop(x: Float, y: Float, u: Float, phase: Float, motion: Float) {
    val p = (phase * 3f) % 1f
    val alpha = (0.4f + 0.6f * motion) * (1f - p * 0.7f)
    val dy = p * 5f * u
    val drop = Path().apply {
        moveTo(x, y - 4f * u + dy)
        cubicTo(x + 3.4f * u, y + 0.5f * u + dy, x + 2.6f * u, y + 3.4f * u + dy, x, y + 3.4f * u + dy)
        cubicTo(x - 2.6f * u, y + 3.4f * u + dy, x - 3.4f * u, y + 0.5f * u + dy, x, y - 4f * u + dy)
        close()
    }
    drawPath(drop, color = Color(0xFF8ECBFF).copy(alpha = alpha))
}
