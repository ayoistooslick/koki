package com.koki.service

import kotlin.math.hypot
import kotlin.math.roundToInt

data class CompanionPosition(val x: Int, val y: Int, val edge: String, val yFraction: Float)

object CompanionGeometry {
    fun clamp(x: Int, y: Int, width: Int, height: Int, charW: Int, charH: Int, minY: Int, maxY: Int, maxX: Int): Pair<Int, Int> {
        val cx = x.coerceIn(0, maxX)
        val cy = y.coerceIn(minY, maxY.coerceAtLeast(minY))
        return cx to cy
    }

    fun snapEdge(centerX: Int, screenWidth: Int): String = if (centerX < screenWidth / 2) "left" else "right"

    fun targetX(edge: String, screenWidth: Int, charW: Int, margin: Int): Int =
        if (edge == "left") margin else (screenWidth - charW - margin).coerceAtLeast(margin)

    fun yFraction(y: Int, minY: Int, maxY: Int): Float {
        val span = (maxY - minY).coerceAtLeast(1)
        return ((y - minY).toFloat() / span).coerceIn(0f, 1f)
    }

    fun restoreY(fraction: Float, minY: Int, maxY: Int): Int =
        (minY + fraction * (maxY - minY)).roundToInt().coerceIn(minY, maxY.coerceAtLeast(minY))

    fun movedEnough(dx: Float, dy: Float, slop: Float): Boolean =
        hypot(dx.toDouble(), dy.toDouble()) > slop
}