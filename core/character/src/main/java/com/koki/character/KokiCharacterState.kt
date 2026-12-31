package com.koki.character

/**
 * The complete, shared set of Koki animation states.
 *
 * Both the main application and the floating companion read from the same
 * [KokiCharacterState] so the two never drift apart. Every state has a
 * distinct expression, posture and motion (see [KokiStateSpec]).
 */
enum class KokiCharacterState {
    IDLE,
    CURIOUS,
    HAPPY,
    GREETING,
    THINKING,
    SLEEP,
    SAD,
    ALERT,
    ANGRY,      // frustrated / overdue responsibility
    URGENT,
    DRAGGING,
    COMPLETED;

    val isAlert: Boolean get() = this == ALERT || this == URGENT || this == ANGRY
    val animationName: String get() = name.lowercase()
}