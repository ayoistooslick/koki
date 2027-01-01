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

/** Koki brand mark: a forest disc with the leaf-crested face of the character. */
@Composable
fun KokiMark(modifier: Modifier = Modifier, size: Dp = 40.dp) {
    Canvas(modifier.size(size)) {
        val u = this.size.minDimension / 100f
        val center = Offset(50f * u, 50f * u)
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF1D3B25), Color(0xFF0E1D13)),
                start = Offset(0f, 0f),
                end = Offset(this.size.width, this.size.height)
            ),
            radius = 48f * u,
            center = center
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x44B9F26B), Color(0x00B9F26B)),
                center = Offset(30f * u, 22f * u),
                radius = 52f * u
            ),
            radius = 48f * u,
            center = center
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.16f),
            radius = 47f * u,
            center = center,
            style = Stroke(width = 1.4f * u)
        )
        // Leaf crest: two bright leaves meeting at the top of the head.
        val leafColor = Color(0xFF8CDF72)
        withTransform({
            translate(50f * u, 38f * u)
            rotate(-32f, Offset.Zero)
        }) {
            val leaf = Path().apply {
                moveTo(0f, 0f)
                cubicTo(9.5f * u, -5f * u, 10f * u, -17f * u, 1.5f * u, -22f * u)
                cubicTo(-6.5f * u, -17f * u, -7f * u, -6f * u, 0f, 0f)
                close()
            }
            drawPath(leaf, color = leafColor)
            drawLine(
                color = Color(0xFF2C6B35),
                start = Offset(0f, -2f * u),
                end = Offset(0.5f * u, -18f * u),
                strokeWidth = 1.6f * u
            )
        }
        withTransform({
            translate(50f * u, 38f * u)
            rotate(32f, Offset.Zero)
        }) {
            val leaf = Path().apply {
                moveTo(0f, 0f)
                cubicTo(9.5f * u, -5f * u, 10f * u, -17f * u, 1.5f * u, -22f * u)
                cubicTo(-6.5f * u, -17f * u, -7f * u, -6f * u, 0f, 0f)
                close()
            }
            drawPath(leaf, color = Color(0xFF6FCB55))
            drawLine(
                color = Color(0xFF2C6B35),
                start = Offset(0f, -2f * u),
                end = Offset(0.5f * u, -18f * u),
                strokeWidth = 1.6f * u
            )
        }
        // Cream face
        drawCircle(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFFF7E8), Color(0xFFF3DFC0)),
                startY = 34f * u,
                endY = 86f * u
            ),
            radius = 26f * u,
            center = Offset(50f * u, 60f * u)
        )
        drawCircle(color = Color.White.copy(alpha = 0.55f), radius = 7f * u, center = Offset(41f * u, 49f * u))
        // Eyes
        drawCircle(color = Color(0xFF102017), radius = 4.4f * u, center = Offset(40.5f * u, 58f * u))
        drawCircle(color = Color(0xFF102017), radius = 4.4f * u, center = Offset(59.5f * u, 58f * u))
        drawCircle(color = Color.White, radius = 1.6f * u, center = Offset(39.1f * u, 56.5f * u))
        drawCircle(color = Color.White, radius = 1.6f * u, center = Offset(58.1f * u, 56.5f * u))
        // Cheeks
        drawCircle(color = Color(0x55FF9A7A), radius = 3.6f * u, center = Offset(33.5f * u, 65f * u))
        drawCircle(color = Color(0x55FF9A7A), radius = 3.6f * u, center = Offset(66.5f * u, 65f * u))
        // Smile
        drawArc(
            color = Color(0xFF102017),
            startAngle = 25f,
            sweepAngle = 130f,
            useCenter = false,
            topLeft = Offset(44f * u, 64f * u),
            size = Size(12f * u, 6.5f * u),
            style = Stroke(width = 2.4f * u)
        )
    }
}
