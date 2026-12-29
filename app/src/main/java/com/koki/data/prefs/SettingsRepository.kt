package com.koki.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore("koki_settings")

@Singleton
class SettingsRepository @Inject constructor(@ApplicationContext private val ctx: Context) {
    private val ds = ctx.dataStore

    val floatingEnabled = pref("floating_enabled", true)
    val gamingMode = pref("gaming_mode", false) // false normal, true gaming notifications
    val autoGameDetect = pref("auto_game_detect", false)
    val quietHoursEnabled = pref("quiet_hours_enabled", false)
    val quietStart = prefInt("quiet_start", 22 * 60)
    val quietEnd = prefInt("quiet_end", 7 * 60)
    val animationIntensity = prefInt("anim_intensity", 100)
    val haptic = pref("haptic", true)
    val defaultSnooze = prefInt("default_snooze", 10)
    val edgeSide = pref("edge_side", "right")

    val overlayX = prefLong("overlay_x", -1)
    val overlayY = prefLong("overlay_y", -1)

    fun pref(key: String, default: Boolean): Flow<Boolean> =
        ds.data.map { it[booleanPreferencesKey(key)] ?: default }
    fun pref(key: String, default: String): Flow<String> =
        ds.data.map { it[stringPreferencesKey(key)] ?: default }
    fun prefInt(key: String, default: Int): Flow<Int> =
        ds.data.map { it[intPreferencesKey(key)] ?: default }
    fun prefLong(key: String, default: Long): Flow<Long> =
        ds.data.map { it[longPreferencesKey(key)] ?: default }

    suspend fun setBool(key: String, value: Boolean) = ds.edit { it[booleanPreferencesKey(key)] = value }
    suspend fun setString(key: String, value: String) = ds.edit { it[stringPreferencesKey(key)] = value }
    suspend fun setInt(key: String, value: Int) = ds.edit { it[intPreferencesKey(key)] = value }
    suspend fun setLong(key: String, value: Long) = ds.edit { it[longPreferencesKey(key)] = value }
}
