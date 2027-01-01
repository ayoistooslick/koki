package com.koki.service

import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

/** Insets that keep the companion clear of system bars and display cutouts. */
data class CompanionInsets(
    val left: Int = 0,
    val top: Int = 0,
    val right: Int = 0,
    val bottom: Int = 0
)

/** Usable display area in window coordinates (top-left origin). */
data class CompanionFrame(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val width: Int get() = (right - left).coerceAtLeast(1)
    val height: Int get() = (bottom - top).coerceAtLeast(1)
}

data class CompanionPlacement(val x: Int, val y: Int)

/**
 * Pure geometry for the floating companion. Kept free of Android types so it
 * can be unit tested for rotation, cutouts, tuck/restore and small screens.
 */
object CompanionGeometry {
    const val EDGE_LEFT = "left"
    const val EDGE_RIGHT = "right"
    const val EDGE_TOP = "top"
    const val TUCKED_VISIBLE_FRACTION = 0.42f

    fun normalizeAnchor(value: String?): String = when (value) {
        EDGE_LEFT, EDGE_RIGHT, EDGE_TOP -> value!!
        else -> EDGE_RIGHT
    }

    /** Safe area inside system bars and display cutouts. */
    fun frame(screenWidth: Int, screenHeight: Int, insets: CompanionInsets): CompanionFrame {
        val left = insets.left.coerceIn(0, (screenWidth / 4).coerceAtLeast(0))
        val top = insets.top.coerceIn(0, (screenHeight / 3).coerceAtLeast(0))
        val right = (screenWidth - insets.right.coerceAtLeast(0)).coerceAtLeast(left + 1)
        val bottom = (screenHeight - insets.bottom.coerceAtLeast(0)).coerceAtLeast(top + 1)
        return CompanionFrame(left, top, right, bottom)
    }

    /** Keeps the companion usable on very small displays. */
    fun fitCharSize(requestedPx: Int, frame: CompanionFrame): Int {
        val limit = (minOf(frame.width, frame.height) * 0.38f).roundToInt().coerceAtLeast(1)
        return requestedPx.coerceAtMost(limit).coerceAtLeast(1)
    }

    fun marginFor(charSize: Int): Int = max(2, charSize / 14)

    /** Clamps to the safe frame during a drag; full circle stays on screen. */
    fun clampDrag(x: Int, y: Int, frame: CompanionFrame, charW: Int, charH: Int): Pair<Int, Int> {
        val maxX = (frame.right - frame.left - charW).coerceAtLeast(0)
        val maxY = (frame.bottom - frame.top - charH).coerceAtLeast(0)
        return (x - frame.left).coerceIn(0, maxX) + frame.left to
            (y - frame.top).coerceIn(0, maxY) + frame.top
    }

    /** Chooses the edge to snap to. Near the top band it anchors to the top,
     *  below the status bar and cutout, otherwise it snaps left or right. */
    fun snapAnchor(centerX: Int, centerY: Int, frame: CompanionFrame, charW: Int, charH: Int): String {
        val topBand = frame.top + max((frame.height * 0.13f).roundToInt(), (charH * 1.25f).roundToInt())
        if (centerY <= topBand) return EDGE_TOP
        val mid = frame.left + frame.width / 2
        return if (centerX < mid) EDGE_LEFT else EDGE_RIGHT
    }

    /** True when the user dragged Koki flush into the chosen edge. */
    fun shouldTuck(releasedX: Int, releasedY: Int, frame: CompanionFrame, charW: Int, charH: Int, anchor: String, edgeThreshold: Int): Boolean {
        val threshold = edgeThreshold.coerceAtLeast(1)
        return when (anchor) {
            EDGE_LEFT -> releasedX <= frame.left + threshold
            EDGE_RIGHT -> releasedX >= frame.right - charW - threshold
            EDGE_TOP -> releasedY <= frame.top + threshold
            else -> false
        }
    }

    /** Fraction along the snap edge: vertical for left/right, horizontal for top. */
    fun fractionAlong(anchor: String, x: Int, y: Int, frame: CompanionFrame, charW: Int, charH: Int, margin: Int): Float {
        return if (anchor == EDGE_TOP) {
            val span = (frame.width - charW - 2 * margin).coerceAtLeast(1)
            ((x - frame.left - margin).toFloat() / span).coerceIn(0f, 1f)
        } else {
            val span = (frame.height - charH - 2 * margin).coerceAtLeast(1)
            ((y - frame.top - margin).toFloat() / span).coerceIn(0f, 1f)
        }
    }

    /** Final position for an anchor, edge fraction and tucked flag. */
    fun placement(anchor: String, fraction: Float, frame: CompanionFrame, charW: Int, charH: Int, margin: Int, tucked: Boolean): CompanionPlacement {
        val f = fraction.coerceIn(0f, 1f)
        val visibleX = (charW * TUCKED_VISIBLE_FRACTION).roundToInt().coerceIn(1, charW)
        val visibleY = (charH * TUCKED_VISIBLE_FRACTION).roundToInt().coerceIn(1, charH)
        return when (normalizeAnchor(anchor)) {
            EDGE_LEFT -> {
                val x = if (tucked) frame.left - (charW - visibleX) else frame.left + margin
                val minY = frame.top + margin
                val maxY = (frame.bottom - charH - margin).coerceAtLeast(minY)
                val y = (minY + f * (maxY - minY)).roundToInt()
                CompanionPlacement(x, y)
            }
            EDGE_TOP -> {
                val y = if (tucked) frame.top - (charH - visibleY) else frame.top + margin
                val minX = frame.left + margin
                val maxX = (frame.right - charW - margin).coerceAtLeast(minX)
                val x = (minX + f * (maxX - minX)).roundToInt()
                CompanionPlacement(x, y)
            }
            else -> {
                val x = if (tucked) frame.right - visibleX else (frame.right - charW - margin)
                val minY = frame.top + margin
                val maxY = (frame.bottom - charH - margin).coerceAtLeast(minY)
                val y = (minY + f * (maxY - minY)).roundToInt()
                CompanionPlacement(x, y)
            }
        }
    }

    // ---- Legacy helpers (kept for existing callers and tests) ----

    fun clamp(x: Int, y: Int, width: Int, height: Int, charW: Int, charH: Int, minY: Int, maxY: Int, maxX: Int): Pair<Int, Int> {
        @Suppress("UNUSED_VARIABLE") val ignored = width
        val cx = x.coerceIn(0, maxX)
        val cy = y.coerceIn(minY, maxY.coerceAtLeast(minY))
        return cx to cy
    }

    fun snapEdge(centerX: Int, screenWidth: Int): String = if (centerX < screenWidth / 2) EDGE_LEFT else EDGE_RIGHT

    fun targetX(edge: String, screenWidth: Int, charW: Int, margin: Int): Int =
        if (edge == EDGE_LEFT) margin else (screenWidth - charW - margin).coerceAtLeast(margin)

    fun yFraction(y: Int, minY: Int, maxY: Int): Float {
        val span = (maxY - minY).coerceAtLeast(1)
        return ((y - minY).toFloat() / span).coerceIn(0f, 1f)
    }

    fun restoreY(fraction: Float, minY: Int, maxY: Int): Int =
        (minY + fraction * (maxY - minY)).roundToInt().coerceIn(minY, maxY.coerceAtLeast(minY))

    fun movedEnough(dx: Float, dy: Float, slop: Float): Boolean =
        hypot(dx.toDouble(), dy.toDouble()) > slop
}
