package com.koki.character

/**
 * Shared animation direction for the 3D renderer and the Canvas renderer.
 *
 * The GLB asset contains one looping clip per state (`KokiCharacterState.animationName`).
 * Both renderers read the same [KokiCharacterState] and the same target pose
 * values below so the in-app and floating Koki always move as one character.
 */
data class KokiPoseTarget(
    val lift: Float,
    val tilt: Float,
    val yaw: Float,
    val scaleX: Float,
    val scaleY: Float
)

object KokiMotionSpec {
    /** Target whole-body transform per state. Units match the Canvas renderer
     *  (lift in percent of character height, tilt in degrees). */
    fun pose(state: KokiCharacterState): KokiPoseTarget = when (state) {
        KokiCharacterState.IDLE -> KokiPoseTarget(0f, 0f, 0f, 1f, 1f)
        KokiCharacterState.CURIOUS -> KokiPoseTarget(-2f, -8f, 0f, 1f, 1f)
        KokiCharacterState.HAPPY -> KokiPoseTarget(-7f, 0f, 0f, 1.03f, 1.04f)
        KokiCharacterState.COMPLETED -> KokiPoseTarget(-12f, 0f, 0f, 1.04f, 1.06f)
        KokiCharacterState.ALERT -> KokiPoseTarget(-18f, -3f, 0f, 1.08f, 0.88f)
        KokiCharacterState.URGENT -> KokiPoseTarget(-25f, 4f, 0f, 1.13f, 0.82f)
        KokiCharacterState.ANGRY -> KokiPoseTarget(-8f, 13f, 0f, 0.94f, 1.09f)
        KokiCharacterState.SLEEP -> KokiPoseTarget(5f, 9f, 0f, 1.03f, 0.97f)
        KokiCharacterState.SAD -> KokiPoseTarget(6f, -5f, 0f, 0.99f, 0.97f)
        KokiCharacterState.THINKING -> KokiPoseTarget(-2f, 6f, 0f, 1f, 1f)
        KokiCharacterState.GREETING -> KokiPoseTarget(-6f, 0f, 0f, 1f, 1f)
        KokiCharacterState.DRAGGING -> KokiPoseTarget(-1f, 4f, 0f, 1.06f, 0.94f)
    }

    /** Playback speed for a state's clip. Due states use punchier timing. */
    fun speed(state: KokiCharacterState): Float = when (state) {
        KokiCharacterState.ALERT -> 1.35f
        KokiCharacterState.URGENT -> 1.65f
        KokiCharacterState.ANGRY -> 1.3f
        KokiCharacterState.COMPLETED, KokiCharacterState.HAPPY, KokiCharacterState.GREETING -> 1.05f
        KokiCharacterState.SLEEP -> 0.85f
        else -> 1f
    }

    /** Visible animation states used by tests and documentation. */
    val animationNames: List<String> get() = KokiCharacterState.entries.map { it.animationName }
}
