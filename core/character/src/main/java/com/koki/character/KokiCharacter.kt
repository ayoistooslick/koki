package com.koki.character

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Reusable character rendering surface. Animation engine can be swapped by
 * replacing this composable; the rest of the app depends only on
 * [KokiCharacterState].
 */
@Composable
fun KokiCharacter(
    state: KokiCharacterState,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    intensity: Float = 1f
) {
    val transition = updateTransition(state, label = "koki")
    val bob by transition.animateFloat(label = "bob") { s ->
        when (s) {
            KokiCharacterState.IDLE -> 0f
            KokiCharacterState.CURIOUS -> -6f
            KokiCharacterState.HAPPY -> -14f
            KokiCharacterState.ALERT -> -18f
            KokiCharacterState.URGENT -> -22f
            KokiCharacterState.SLEEP -> 0f
            KokiCharacterState.SAD -> 4f
            KokiCharacterState.THINKING -> -3f
            KokiCharacterState.GREETING -> -10f
            KokiCharacterState.DRAGGING -> 0f
        }
    }
    val scale by transition.animateFloat(label = "scale") { s ->
        when (s) {
            KokiCharacterState.HAPPY, KokiCharacterState.ALERT, KokiCharacterState.URGENT -> 1.08f
            KokiCharacterState.SAD -> 0.96f
            else -> 1f
        }
    }
    val infinite = rememberInfiniteTransition(label = "idle")
    val breath by infinite.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2800, easing = EaseInOutSine)),
        label = "breath"
    )
    val blink by infinite.animateFloat(
        initialValue = 1f, targetValue = 0.05f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 4600
                1f at 0; 1f at 4400; 0.05f at 4500; 1f at 4600
            }
        ),
        label = "blink"
    )
    val idleBob = if (state == KokiCharacterState.IDLE) (breath * 2f - 1f) * 3f * intensity else 0f

    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f + bob * intensity + idleBob
        val r = this.size.minDimension / 2.4f * scale
        // shadow
        drawOval(
            color = Color(0x2217241F),
            topLeft = Offset(cx - r * 1.1f, cy + r * 0.9f),
            size = androidx.compose.ui.geometry.Size(r * 2.2f, r * 0.5f)
        )
        // body
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFF1D9), Color(0xFFF4D7AE), Color(0xFFDDAF83)),
                center = Offset(cx, cy),
                radius = r
            ),
            radius = r, center = Offset(cx, cy)
        )
        // crest
        drawOval(
            color = Color(0xFFB8F36B),
            topLeft = Offset(cx - r * 0.35f, cy - r * 1.15f),
            size = androidx.compose.ui.geometry.Size(r * 0.7f, r * 0.9f)
        )
        // eyes
        val eyeY = cy - r * 0.1f
        val eyeR = r * 0.22f
        val blinkScale = if (state == KokiCharacterState.SLEEP) 0.15f else blink
        drawOval(
            color = Color(0xFF24342F),
            topLeft = Offset(cx - r * 0.45f - eyeR, eyeY - eyeR * blinkScale),
            size = androidx.compose.ui.geometry.Size(eyeR * 2, eyeR * 2 * blinkScale)
        )
        drawOval(
            color = Color(0xFF24342F),
            topLeft = Offset(cx + r * 0.45f - eyeR, eyeY - eyeR * blinkScale),
            size = androidx.compose.ui.geometry.Size(eyeR * 2, eyeR * 2 * blinkScale)
        )
        // highlight
        drawCircle(color = Color.White, radius = eyeR * 0.35f, center = Offset(cx - r * 0.45f - eyeR * 0.2f, eyeY - eyeR * 0.3f))
        drawCircle(color = Color.White, radius = eyeR * 0.35f, center = Offset(cx + r * 0.45f - eyeR * 0.2f, eyeY - eyeR * 0.3f))
        // mouth
        val mouthY = cy + r * 0.35f
        if (state == KokiCharacterState.HAPPY) {
            drawArc(
                color = Color(0xFF8F5E51),
                startAngle = 0f, sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(cx - r * 0.25f, mouthY - r * 0.1f),
                size = androidx.compose.ui.geometry.Size(r * 0.5f, r * 0.3f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4f)
            )
        } else if (state == KokiCharacterState.SAD) {
            drawArc(
                color = Color(0xFF8F5E51),
                startAngle = 180f, sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(cx - r * 0.25f, mouthY),
                size = androidx.compose.ui.geometry.Size(r * 0.5f, r * 0.3f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4f)
            )
        } else {
            drawLine(
                color = Color(0xFF8F5E51),
                start = Offset(cx - r * 0.15f, mouthY),
                end = Offset(cx + r * 0.15f, mouthY),
                strokeWidth = 4f
            )
        }
        // alert ring
        if (state == KokiCharacterState.ALERT || state == KokiCharacterState.URGENT) {
            drawCircle(
                color = Color(0x88B8F36B),
                radius = r * 1.35f, center = Offset(cx, cy),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4f)
            )
        }
    }
}
