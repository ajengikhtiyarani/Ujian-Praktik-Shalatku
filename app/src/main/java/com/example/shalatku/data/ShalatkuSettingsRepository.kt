package com.example.shalatku.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
interface RoundSizeRepository {
    val roundSize: Flow<Int>
    suspend fun setRoundSize(size: Int)
}

interface PrayerCalculationSettingsRepository {
    val madhab: Flow<Int>
    val calculationMethod: Flow<Int>
    val adzanNotificationsEnabled: Flow<Boolean>
    suspend fun setMadhab(madhab: Int)
    suspend fun setCalculationMethod(method: Int)
    suspend fun setAdzanNotificationsEnabled(enabled: Boolean)
}

class ShalatkuSettingsRepository(private val context: Context) :
    RoundSizeRepository, PrayerCalculationSettingsRepository {

    private val prefs: Flow<androidx.datastore.preferences.core.Preferences> =
        context.dataStore.data
            .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }

    override val roundSize: Flow<Int> = prefs.map { it[ShalatkuPreferencesKeys.ROUND_SIZE] ?: 33 }

    override val madhab: Flow<Int> = prefs.map { it[ShalatkuPreferencesKeys.MADHAB] ?: 0 }

    override val calculationMethod: Flow<Int> =
        prefs.map { it[ShalatkuPreferencesKeys.CALCULATION_METHOD] ?: 2 }

    override val adzanNotificationsEnabled: Flow<Boolean> =
        prefs.map { it[ShalatkuPreferencesKeys.ADZAN_NOTIFICATIONS_ENABLED] ?: false }

    override suspend fun setRoundSize(size: Int) {
        context.dataStore.edit { it[ShalatkuPreferencesKeys.ROUND_SIZE] = size }
    }

    override suspend fun setMadhab(madhab: Int) {
        context.dataStore.edit { it[ShalatkuPreferencesKeys.MADHAB] = madhab }
    }

    override suspend fun setCalculationMethod(method: Int) {
        context.dataStore.edit { it[ShalatkuPreferencesKeys.CALCULATION_METHOD] = method }
    }

    override suspend fun setAdzanNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[ShalatkuPreferencesKeys.ADZAN_NOTIFICATIONS_ENABLED] = enabled }
    }
}
