package com.koki

import com.google.common.truth.Truth.assertThat
import com.koki.service.CompanionGeometry
import org.junit.Test

class CompanionGeometryTest {
    @Test
    fun clampKeepsInsideBounds() {
        val (x, y) = CompanionGeometry.clamp(1000, -5, 100, 100, 80, 80, 10, 90, 200)
        assertThat(x).isEqualTo(200)
        assertThat(y).isEqualTo(10)
    }

    @Test
    fun snapEdgeLeft() {
        assertThat(CompanionGeometry.snapEdge(100, 400)).isEqualTo("left")
    }

    @Test
    fun snapEdgeRight() {
        assertThat(CompanionGeometry.snapEdge(300, 400)).isEqualTo("right")
    }

    @Test
    fun targetXRight() {
        assertThat(CompanionGeometry.targetX("right", 400, 80, 8)).isEqualTo(312)
    }

    @Test
    fun yFractionRoundTrip() {
        val f = CompanionGeometry.yFraction(50, 10, 90)
        val y = CompanionGeometry.restoreY(f, 10, 90)
        assertThat(y).isEqualTo(50)
    }

    @Test
    fun movedEnough() {
        assertThat(CompanionGeometry.movedEnough(10f, 0f, 5f)).isTrue()
        assertThat(CompanionGeometry.movedEnough(2f, 2f, 5f)).isFalse()
    }
}