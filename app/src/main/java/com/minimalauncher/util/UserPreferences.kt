package com.minimalauncher.util

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "user_prefs")

@Singleton
class UserPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val store = context.dataStore

    companion object {
        val KEY_DELAY_SECONDS = intPreferencesKey("delay_seconds")
        val KEY_ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val KEY_BEDTIME_ACTIVE = booleanPreferencesKey("bedtime_currently_active")
        val KEY_FOCUS_PRESET_1 = intPreferencesKey("focus_preset_1")
        val KEY_FOCUS_PRESET_2 = intPreferencesKey("focus_preset_2")
        val KEY_FOCUS_PRESET_3 = intPreferencesKey("focus_preset_3")
    }

    val delaySeconds: Flow<Int> = store.data.map { it[KEY_DELAY_SECONDS] ?: 15 }
    val onboardingDone: Flow<Boolean> = store.data.map { it[KEY_ONBOARDING_DONE] ?: false }
    val bedtimeCurrentlyActive: Flow<Boolean> = store.data.map { it[KEY_BEDTIME_ACTIVE] ?: false }

    val focusPresets: Flow<List<Int>> = store.data.map {
        listOf(
            it[KEY_FOCUS_PRESET_1] ?: 15,
            it[KEY_FOCUS_PRESET_2] ?: 30,
            it[KEY_FOCUS_PRESET_3] ?: 60,
        )
    }

    suspend fun setDelaySeconds(seconds: Int) {
        store.edit { it[KEY_DELAY_SECONDS] = seconds }
    }

    suspend fun setOnboardingDone(done: Boolean) {
        store.edit { it[KEY_ONBOARDING_DONE] = done }
    }

    suspend fun setBedtimeActive(active: Boolean) {
        store.edit { it[KEY_BEDTIME_ACTIVE] = active }
    }

    suspend fun setFocusPresets(p1: Int, p2: Int, p3: Int) {
        store.edit {
            it[KEY_FOCUS_PRESET_1] = p1
            it[KEY_FOCUS_PRESET_2] = p2
            it[KEY_FOCUS_PRESET_3] = p3
        }
    }
}
