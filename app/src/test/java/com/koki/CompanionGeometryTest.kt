package com.koki

import com.google.common.truth.Truth.assertThat
import com.koki.service.CompanionFrame
import com.koki.service.CompanionGeometry
import com.koki.service.CompanionInsets
import org.junit.Test

class CompanionGeometryTest {

    // 1080x2400 phone with a 120 px top cutout/status inset and 80 px navigation inset.
    private val frame = CompanionGeometry.frame(1080, 2400, CompanionInsets(left = 0, top = 120, right = 0, bottom = 80))

    @Test
    fun frameRemovesSystemBarsAndCutout() {
        assertThat(frame).isEqualTo(CompanionFrame(left = 0, top = 120, right = 1080, bottom = 2320))
        assertThat(frame.width).isEqualTo(1080)
        assertThat(frame.height).isEqualTo(2200)
    }

    @Test
    fun frameSurvivesInsetsLargerThanScreen() {
        val tiny = CompanionGeometry.frame(200, 200, CompanionInsets(left = 500, top = 500, right = 500, bottom = 500))
        assertThat(tiny.width).isAtLeast(1)
        assertThat(tiny.height).isAtLeast(1)
    }

    @Test
    fun fitCharSizeShrinksOnSmallScreens() {
        val small = CompanionGeometry.frame(320, 480, CompanionInsets())
        val fitted = CompanionGeometry.fitCharSize(160, small)
        assertThat(fitted).isEqualTo(kotlin.math.round(320 * 0.38f).toInt())
        assertThat(CompanionGeometry.fitCharSize(120, frame)).isEqualTo(120)
    }

    @Test
    fun clampDragKeepsFullCircleOnScreen() {
        val (x1, y1) = CompanionGeometry.clampDrag(2000, 5000, frame, 160, 160)
        assertThat(x1).isEqualTo(frame.right - 160)
        assertThat(y1).isEqualTo(frame.bottom - 160)
        val (x2, y2) = CompanionGeometry.clampDrag(-50, -50, frame, 160, 160)
        assertThat(x2).isEqualTo(frame.left)
        assertThat(y2).isEqualTo(frame.top)
    }

    @Test
    fun snapAnchorChoosesNearestEdge() {
        // Near the top band (below the cutout) → top.
        assertThat(CompanionGeometry.snapAnchor(540, 260, frame, 160, 160)).isEqualTo(CompanionGeometry.EDGE_TOP)
        // Left half, mid height → left.
        assertThat(CompanionGeometry.snapAnchor(200, 1200, frame, 160, 160)).isEqualTo(CompanionGeometry.EDGE_LEFT)
        // Right half, mid height → right.
        assertThat(CompanionGeometry.snapAnchor(900, 1200, frame, 160, 160)).isEqualTo(CompanionGeometry.EDGE_RIGHT)
    }

    @Test
    fun shouldTuckOnlyWhenReleasedAtTheChosenEdge() {
        val left = CompanionGeometry.EDGE_LEFT
        assertThat(CompanionGeometry.shouldTuck(frame.left, 800, frame, 160, 160, left, 24)).isTrue()
        assertThat(CompanionGeometry.shouldTuck(frame.left + 60, 800, frame, 160, 160, left, 24)).isFalse()
        assertThat(
            CompanionGeometry.shouldTuck(frame.right - 160, 800, frame, 160, 160, CompanionGeometry.EDGE_RIGHT, 24)
        ).isTrue()
        assertThat(
            CompanionGeometry.shouldTuck(300, frame.top, frame, 160, 160, CompanionGeometry.EDGE_TOP, 24)
        ).isTrue()
    }

    @Test
    fun placementSnapsToRightEdgeBelowCutout() {
        val margin = CompanionGeometry.marginFor(160)
        val pos = CompanionGeometry.placement(CompanionGeometry.EDGE_RIGHT, 0.24f, frame, 160, 160, margin, tucked = false)
        assertThat(pos.x).isEqualTo(frame.right - 160 - margin)
        assertThat(pos.y).isAtLeast(frame.top + margin)
        assertThat(pos.y).isAtMost(frame.bottom - 160 - margin)
    }

    @Test
    fun topPlacementStaysBelowCutout() {
        val margin = CompanionGeometry.marginFor(160)
        val pos = CompanionGeometry.placement(CompanionGeometry.EDGE_TOP, 0.82f, frame, 160, 160, margin, tucked = false)
        assertThat(pos.y).isEqualTo(frame.top + margin)
        assertThat(pos.y).isAtLeast(120)
        assertThat(pos.x + 160).isAtMost(frame.right)
    }

    @Test
    fun tuckKeepsHandleVisibleAndRestoreReturnsToEdge() {
        val margin = CompanionGeometry.marginFor(160)
        val visible = (160 * CompanionGeometry.TUCKED_VISIBLE_FRACTION).toInt()
        val tucked = CompanionGeometry.placement(CompanionGeometry.EDGE_RIGHT, 0.5f, frame, 160, 160, margin, tucked = true)
        assertThat(tucked.x).isEqualTo(frame.right - visible)
        assertThat(tucked.x + 160 - frame.right).isEqualTo(160 - visible)
        val restored = CompanionGeometry.placement(CompanionGeometry.EDGE_RIGHT, 0.5f, frame, 160, 160, margin, tucked = false)
        assertThat(restored.x).isEqualTo(frame.right - 160 - margin)
        val leftTucked = CompanionGeometry.placement(CompanionGeometry.EDGE_LEFT, 0.5f, frame, 160, 160, margin, tucked = true)
        assertThat(leftTucked.x + 160).isEqualTo(visible)
        val topTucked = CompanionGeometry.placement(CompanionGeometry.EDGE_TOP, 0.5f, frame, 160, 160, margin, tucked = true)
        assertThat(topTucked.y).isEqualTo(frame.top - (160 - visible))
    }

    @Test
    fun fractionAlongRoundTripsVerticalPosition() {
        val margin = CompanionGeometry.marginFor(160)
        val start = CompanionGeometry.placement(CompanionGeometry.EDGE_RIGHT, 0.37f, frame, 160, 160, margin, tucked = false)
        val fraction = CompanionGeometry.fractionAlong(
            CompanionGeometry.EDGE_RIGHT, start.x, start.y, frame, 160, 160, margin
        )
        val again = CompanionGeometry.placement(CompanionGeometry.EDGE_RIGHT, fraction, frame, 160, 160, margin, tucked = false)
        assertThat(kotlin.math.abs(again.y - start.y)).isAtMost(1)
    }

    @Test
    fun rotationMovesPlacementIntoNewSafeFrame() {
        val landscape = CompanionGeometry.frame(2400, 1080, CompanionInsets(left = 100, top = 40, right = 60, bottom = 60))
        val margin = CompanionGeometry.marginFor(160)
        val pos = CompanionGeometry.placement(CompanionGeometry.EDGE_RIGHT, 0.9f, landscape, 160, 160, margin, tucked = false)
        assertThat(pos.x).isEqualTo(landscape.right - 160 - margin)
        assertThat(pos.y + 160).isAtMost(landscape.bottom)
        assertThat(pos.x).isAtLeast(landscape.left)
    }

    @Test
    fun tuckedCompanionNeverCompletelyOffScreen() {
        val margin = CompanionGeometry.marginFor(160)
        for (anchor in listOf(CompanionGeometry.EDGE_LEFT, CompanionGeometry.EDGE_RIGHT, CompanionGeometry.EDGE_TOP)) {
            val pos = CompanionGeometry.placement(anchor, 0.5f, frame, 160, 160, margin, tucked = true)
            val visibleX = minOf(pos.x + 160, frame.right) - maxOf(pos.x, frame.left)
            val visibleY = minOf(pos.y + 160, frame.bottom) - maxOf(pos.y, frame.top)
            assertThat(maxOf(visibleX, visibleY)).isGreaterThan(0)
        }
    }

    @Test
    fun normalizeAnchorFallsBackToRight() {
        assertThat(CompanionGeometry.normalizeAnchor("top")).isEqualTo(CompanionGeometry.EDGE_TOP)
        assertThat(CompanionGeometry.normalizeAnchor("weird")).isEqualTo(CompanionGeometry.EDGE_RIGHT)
        assertThat(CompanionGeometry.normalizeAnchor(null)).isEqualTo(CompanionGeometry.EDGE_RIGHT)
    }

    @Test
    fun legacyHelpersStillAgree() {
        assertThat(CompanionGeometry.snapEdge(100, 400)).isEqualTo("left")
        assertThat(CompanionGeometry.targetX("right", 400, 80, 8)).isEqualTo(312)
        val f = CompanionGeometry.yFraction(50, 10, 90)
        assertThat(CompanionGeometry.restoreY(f, 10, 90)).isEqualTo(50)
        assertThat(CompanionGeometry.movedEnough(10f, 0f, 5f)).isTrue()
        assertThat(CompanionGeometry.movedEnough(2f, 2f, 5f)).isFalse()
    }
}
