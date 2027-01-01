package com.koki.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.kokiDataStore by preferencesDataStore(name = "koki_settings")

object PrefKeys {
    val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    val FLOATING_ENABLED = booleanPreferencesKey("floating_enabled")
    val GAMING_MODE = booleanPreferencesKey("gaming_mode")
    val AUTO_GAME_DETECT = booleanPreferencesKey("auto_game_detect")
    val QUIET_HOURS_ENABLED = booleanPreferencesKey("quiet_hours_enabled")
    val QUIET_START = intPreferencesKey("quiet_start")
    val QUIET_END = intPreferencesKey("quiet_end")
    val ANIMATION_INTENSITY = intPreferencesKey("animation_intensity")
    val HAPTIC = booleanPreferencesKey("haptic")
    val DEFAULT_SNOOZE = intPreferencesKey("default_snooze")
    val REMINDER_SOUND = booleanPreferencesKey("reminder_sound")
    val COMPANION_BELL_ENABLED = booleanPreferencesKey("companion_bell_enabled")
    val COMPANION_BELL_VOLUME = intPreferencesKey("companion_bell_volume")
    val COMPANION_BELL_POLICY = stringPreferencesKey("companion_bell_policy")
    /** Legacy key kept so upgraded installs keep the side they chose. */
    val COMPANION_EDGE = stringPreferencesKey("companion_edge")
    /** "left", "right" or "top". */
    val COMPANION_ANCHOR = stringPreferencesKey("companion_anchor")
    val COMPANION_Y = floatPreferencesKey("companion_y")
    val COMPANION_TUCKED = booleanPreferencesKey("companion_tucked")
    /** "compact", "standard" or "large". */
    val COMPANION_SIZE = stringPreferencesKey("companion_size")
    val COMPANION_EDGE_TUCK = booleanPreferencesKey("companion_edge_tuck")
}

const val DEFAULT_COMPANION_Y = 0.24f
const val LEGACY_DEFAULT_COMPANION_Y = 0.42f

data class SettingsSnapshot(
    val onboardingCompleted: Boolean = false,
    val floatingEnabled: Boolean = true,
    val gamingMode: Boolean = false,
    val autoGameDetect: Boolean = false,
    val quietHoursEnabled: Boolean = false,
    val quietStart: Int = 22 * 60,
    val quietEnd: Int = 7 * 60,
    val animationIntensity: Int = 100,
    val haptic: Boolean = true,
    val defaultSnooze: Int = 10,
    val reminderSound: Boolean = true,
    val companionBellEnabled: Boolean = true,
    val companionBellVolume: Int = 70,
    val companionBellPolicy: String = "once",
    val companionEdge: String = "right",
    val companionAnchor: String = "right",
    val companionY: Float = DEFAULT_COMPANION_Y,
    val companionTucked: Boolean = false,
    val companionSize: String = "standard",
    val companionTuckAtEdge: Boolean = true
)

private fun Preferences.bool(key: Preferences.Key<Boolean>, default: Boolean) = this[key] ?: default

private fun normalizeAnchor(value: String?): String = when (value) {
    "left", "right", "top" -> value
    else -> "right"
}

private fun normalizeSize(value: String?): String = when (value) {
    "compact", "large" -> value
    else -> "standard"
}

private fun normalizeY(raw: Float): Float {
    val safe = raw.coerceIn(0f, 1f)
    // v1.2.0 shipped 0.42 as its default, which placed Koki near the screen
    // middle. Upgrade that default to the upper edge; real user positions stay.
    return if (kotlin.math.abs(safe - LEGACY_DEFAULT_COMPANION_Y) < 0.001f) DEFAULT_COMPANION_Y else safe
}

@Singleton
class SettingsRepository @Inject constructor(@ApplicationContext private val ctx: Context) {
    private val ds = ctx.kokiDataStore

    val onboardingCompleted: Flow<Boolean> = ds.data.map { it[PrefKeys.ONBOARDING_COMPLETED] ?: false }
    val floatingEnabled: Flow<Boolean> = ds.data.map { it[PrefKeys.FLOATING_ENABLED] ?: true }
    val gamingMode: Flow<Boolean> = ds.data.map { it[PrefKeys.GAMING_MODE] ?: false }
    val autoGameDetect: Flow<Boolean> = ds.data.map { it[PrefKeys.AUTO_GAME_DETECT] ?: false }
    val quietHoursEnabled: Flow<Boolean> = ds.data.map { it[PrefKeys.QUIET_HOURS_ENABLED] ?: false }
    val quietStart: Flow<Int> = ds.data.map { it[PrefKeys.QUIET_START] ?: (22 * 60) }
    val quietEnd: Flow<Int> = ds.data.map { it[PrefKeys.QUIET_END] ?: (7 * 60) }
    val animationIntensity: Flow<Int> = ds.data.map { it[PrefKeys.ANIMATION_INTENSITY] ?: 100 }
    val haptic: Flow<Boolean> = ds.data.map { it[PrefKeys.HAPTIC] ?: true }
    val defaultSnooze: Flow<Int> = ds.data.map { it[PrefKeys.DEFAULT_SNOOZE] ?: 10 }
    val reminderSound: Flow<Boolean> = ds.data.map { it[PrefKeys.REMINDER_SOUND] ?: true }
    val companionBellEnabled: Flow<Boolean> = ds.data.map { it[PrefKeys.COMPANION_BELL_ENABLED] ?: true }
    val companionBellVolume: Flow<Int> = ds.data.map { it[PrefKeys.COMPANION_BELL_VOLUME] ?: 70 }
    val companionBellPolicy: Flow<String> = ds.data.map { it[PrefKeys.COMPANION_BELL_POLICY] ?: "once" }
    val companionAnchor: Flow<String> = ds.data.map { p ->
        normalizeAnchor(p[PrefKeys.COMPANION_ANCHOR] ?: p[PrefKeys.COMPANION_EDGE])
    }
    val companionEdge: Flow<String> = companionAnchor
    val companionY: Flow<Float> = ds.data.map { normalizeY(it[PrefKeys.COMPANION_Y] ?: DEFAULT_COMPANION_Y) }
    val companionTucked: Flow<Boolean> = ds.data.map { it[PrefKeys.COMPANION_TUCKED] ?: false }
    val companionSize: Flow<String> = ds.data.map { normalizeSize(it[PrefKeys.COMPANION_SIZE]) }
    val companionTuckAtEdge: Flow<Boolean> = ds.data.map { it[PrefKeys.COMPANION_EDGE_TUCK] ?: true }

    suspend fun snapshot(): SettingsSnapshot {
        val p = ds.data.first()
        val anchor = normalizeAnchor(p[PrefKeys.COMPANION_ANCHOR] ?: p[PrefKeys.COMPANION_EDGE])
        return SettingsSnapshot(
            onboardingCompleted = p.bool(PrefKeys.ONBOARDING_COMPLETED, false),
            floatingEnabled = p.bool(PrefKeys.FLOATING_ENABLED, true),
            gamingMode = p.bool(PrefKeys.GAMING_MODE, false),
            autoGameDetect = p.bool(PrefKeys.AUTO_GAME_DETECT, false),
            quietHoursEnabled = p.bool(PrefKeys.QUIET_HOURS_ENABLED, false),
            quietStart = p[PrefKeys.QUIET_START] ?: (22 * 60),
            quietEnd = p[PrefKeys.QUIET_END] ?: (7 * 60),
            animationIntensity = p[PrefKeys.ANIMATION_INTENSITY] ?: 100,
            haptic = p.bool(PrefKeys.HAPTIC, true),
            defaultSnooze = p[PrefKeys.DEFAULT_SNOOZE] ?: 10,
            reminderSound = p.bool(PrefKeys.REMINDER_SOUND, true),
            companionBellEnabled = p.bool(PrefKeys.COMPANION_BELL_ENABLED, true),
            companionBellVolume = p[PrefKeys.COMPANION_BELL_VOLUME] ?: 70,
            companionBellPolicy = p[PrefKeys.COMPANION_BELL_POLICY] ?: "once",
            companionEdge = anchor,
            companionAnchor = anchor,
            companionY = normalizeY(p[PrefKeys.COMPANION_Y] ?: DEFAULT_COMPANION_Y),
            companionTucked = p.bool(PrefKeys.COMPANION_TUCKED, false),
            companionSize = normalizeSize(p[PrefKeys.COMPANION_SIZE]),
            companionTuckAtEdge = p.bool(PrefKeys.COMPANION_EDGE_TUCK, true)
        )
    }

    suspend fun setOnboardingCompleted(value: Boolean) = ds.edit { it[PrefKeys.ONBOARDING_COMPLETED] = value }
    suspend fun setFloatingEnabled(value: Boolean) = ds.edit { it[PrefKeys.FLOATING_ENABLED] = value }
    suspend fun setGamingMode(value: Boolean) = ds.edit { it[PrefKeys.GAMING_MODE] = value }
    suspend fun setAutoGameDetect(value: Boolean) = ds.edit { it[PrefKeys.AUTO_GAME_DETECT] = value }
    suspend fun setQuietHoursEnabled(value: Boolean) = ds.edit { it[PrefKeys.QUIET_HOURS_ENABLED] = value }
    suspend fun setQuietStart(minuteOfDay: Int) = ds.edit { it[PrefKeys.QUIET_START] = minuteOfDay.coerceIn(0, 1439) }
    suspend fun setQuietEnd(minuteOfDay: Int) = ds.edit { it[PrefKeys.QUIET_END] = minuteOfDay.coerceIn(0, 1439) }
    suspend fun setAnimationIntensity(value: Int) = ds.edit { it[PrefKeys.ANIMATION_INTENSITY] = value.coerceIn(0, 100) }
    suspend fun setHaptic(value: Boolean) = ds.edit { it[PrefKeys.HAPTIC] = value }
    suspend fun setDefaultSnooze(minutes: Int) = ds.edit { it[PrefKeys.DEFAULT_SNOOZE] = minutes.coerceIn(1, 24 * 60) }
    suspend fun setReminderSound(value: Boolean) = ds.edit { it[PrefKeys.REMINDER_SOUND] = value }
    suspend fun setCompanionBellEnabled(value: Boolean) = ds.edit { it[PrefKeys.COMPANION_BELL_ENABLED] = value }
    suspend fun setCompanionBellVolume(value: Int) = ds.edit { it[PrefKeys.COMPANION_BELL_VOLUME] = value.coerceIn(0, 100) }
    suspend fun setCompanionBellPolicy(value: String) = ds.edit { it[PrefKeys.COMPANION_BELL_POLICY] = if (value == "each") "each" else "once" }

    suspend fun setCompanionAnchor(anchor: String, fraction: Float = DEFAULT_COMPANION_Y) = ds.edit {
        val edge = normalizeAnchor(anchor)
        it[PrefKeys.COMPANION_ANCHOR] = edge
        it[PrefKeys.COMPANION_EDGE] = edge
        it[PrefKeys.COMPANION_Y] = fraction.coerceIn(0f, 1f)
        it[PrefKeys.COMPANION_TUCKED] = false
    }

    suspend fun setCompanionPosition(edge: String, yFraction: Float) = setCompanionAnchor(edge, yFraction)
    suspend fun setCompanionPlacement(anchor: String, fraction: Float, tucked: Boolean) = ds.edit {
        val edge = normalizeAnchor(anchor)
        it[PrefKeys.COMPANION_ANCHOR] = edge
        it[PrefKeys.COMPANION_EDGE] = edge
        it[PrefKeys.COMPANION_Y] = fraction.coerceIn(0f, 1f)
        it[PrefKeys.COMPANION_TUCKED] = tucked
    }
    suspend fun setCompanionTucked(value: Boolean) = ds.edit { it[PrefKeys.COMPANION_TUCKED] = value }
    suspend fun setCompanionSize(size: String) = ds.edit { it[PrefKeys.COMPANION_SIZE] = normalizeSize(size) }
    suspend fun setCompanionTuckAtEdge(value: Boolean) = ds.edit { it[PrefKeys.COMPANION_EDGE_TUCK] = value }
    suspend fun resetCompanionPosition() = setCompanionAnchor("right", DEFAULT_COMPANION_Y)
}
