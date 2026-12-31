package com.koki.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.koki.ui.theme.Koki

/** Distinctive Koki brand mark: a glass disc with the leaf-crested face. */
@Composable
fun KokiMark(modifier: Modifier = Modifier, size: Dp = 40.dp) {
    val p = Koki.palette
    Canvas(modifier.size(size)) {
        val u = this.size.minDimension / 100f
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(p.accent.copy(alpha = 0.95f), p.accentSecondary.copy(alpha = 0.9f)),
                start = Offset(0f, 0f),
                end = Offset(this.size.width, this.size.height)
            ),
            radius = 48f * u,
            center = Offset(50f * u, 50f * u)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x66FFFFFF), Color(0x00FFFFFF)),
                center = Offset(34f * u, 28f * u),
                radius = 48f * u
            ),
            radius = 48f * u,
            center = Offset(50f * u, 50f * u)
        )
        // Leaf crest
        withTransform({
            translate(50f * u, 36f * u)
            rotate(-24f, Offset.Zero)
        }) {
            val leaf = Path().apply {
                moveTo(0f, 0f)
                cubicTo(9f * u, -7f * u, 8f * u, -17f * u, 0f, -20f * u)
                cubicTo(-8f * u, -17f * u, -9f * u, -7f * u, 0f, 0f)
                close()
            }
            drawPath(leaf, color = Color(0xFF0B2A1C))
        }
        withTransform({
            translate(50f * u, 36f * u)
            rotate(26f, Offset.Zero)
        }) {
            val leaf = Path().apply {
                moveTo(0f, 0f)
                cubicTo(9f * u, -7f * u, 8f * u, -17f * u, 0f, -20f * u)
                cubicTo(-8f * u, -17f * u, -9f * u, -7f * u, 0f, 0f)
                close()
            }
            drawPath(leaf, color = Color(0xFF0B2A1C))
        }
        // Face
        drawCircle(color = Color(0xFFFBF2E2), radius = 25f * u, center = Offset(50f * u, 59f * u))
        drawCircle(color = Color(0xFF0B2A1C), radius = 4.2f * u, center = Offset(40.5f * u, 56f * u))
        drawCircle(color = Color(0xFF0B2A1C), radius = 4.2f * u, center = Offset(59.5f * u, 56f * u))
        drawCircle(color = Color.White, radius = 1.4f * u, center = Offset(39.2f * u, 54.6f * u))
        drawCircle(color = Color.White, radius = 1.4f * u, center = Offset(58.2f * u, 54.6f * u))
        drawArc(
            color = Color(0xFF0B2A1C),
            startAngle = 25f,
            sweepAngle = 130f,
            useCenter = false,
            topLeft = Offset(44.5f * u, 62f * u),
            size = Size(11f * u, 6f * u),
            style = Stroke(width = 2.2f * u)
        )
    }
}
